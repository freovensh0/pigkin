package host

import (
	"encoding/json"
	"fmt"
	"net"
	"runtime"
	"sync"
	"testing"
	"time"
)

// appSide is the Android end of a test connection. Polling in a goroutine keeps
// net.Pipe, which has no buffer, from blocking the host's writes.
type appSide struct {
	incoming chan Message
	conn     net.Conn
}

func newAppSide(conn net.Conn) *appSide {
	app := &appSide{incoming: make(chan Message, 8), conn: conn}
	scanner := ScanLines(conn)
	go func() {
		defer close(app.incoming)
		for scanner.Scan() {
			var message Message
			if err := json.Unmarshal(scanner.Bytes(), &message); err == nil {
				app.incoming <- message
			}
		}
	}()
	return app
}

func (a *appSide) read(t *testing.T) Message {
	t.Helper()
	select {
	case message, ok := <-a.incoming:
		if !ok {
			t.Fatal("no line from the host")
		}
		return message
	case <-time.After(2 * time.Second):
		t.Fatal("timed out waiting for a line from the host")
	}
	return nil
}

func (a *appSide) write(t *testing.T, message Message) {
	t.Helper()
	line, err := EncodeLine(message)
	if err != nil {
		t.Fatal(err)
	}
	if _, err := a.conn.Write(line); err != nil {
		t.Fatal(err)
	}
}

func TestConnectionQueuesMessagesBeforeListen(t *testing.T) {
	hostSide, appConn := net.Pipe()
	app := newAppSide(appConn)
	defer appConn.Close()
	conn := NewConnection(hostSide)

	conn.Send(Message{"type": "pigkin_hello"})
	if hello := app.read(t); hello["type"] != "pigkin_hello" {
		t.Fatalf("got %v", hello)
	}

	// The request arrives before the mode listens: it must be queued, not lost.
	app.write(t, Message{"type": "pigkin_request", "params": Message{"op": "sessions"}})
	request, status := conn.First(time.Second)
	if status != FirstMessage || request["type"] != "pigkin_request" {
		t.Fatalf("got %v, %v", request, status)
	}

	delivered := make(chan Message, 1)
	conn.Listen(func(message Message) { delivered <- message })
	app.write(t, Message{"type": "pigkin_list", "id": 7.0})
	select {
	case message := <-delivered:
		if message["type"] != "pigkin_list" {
			t.Fatalf("got %v", message)
		}
	case <-time.After(time.Second):
		t.Fatal("listener did not receive the message")
	}
}

func TestConnectionRawForwardsLinesAfterRequest(t *testing.T) {
	hostSide, appConn := net.Pipe()
	defer appConn.Close()
	conn := NewConnection(hostSide)

	first, _ := EncodeLine(Message{"type": "pigkin_request"})
	next, _ := EncodeLine(Message{"type": "prompt", "id": "r1"})
	last, _ := EncodeLine(Message{"type": "abort", "id": "r2"})
	go func() { _, _ = appConn.Write(append(append(first, next...), last...)) }()

	request, status := conn.First(time.Second)
	if status != FirstMessage || request["type"] != "pigkin_request" {
		t.Fatalf("got %v, %v", request, status)
	}
	lines := conn.Raw()
	for _, want := range []string{"prompt", "abort"} {
		select {
		case line := <-lines:
			var message Message
			if err := json.Unmarshal(line, &message); err != nil || message["type"] != want {
				t.Fatalf("got %s, want %s", line, want)
			}
		case <-time.After(time.Second):
			t.Fatalf("timed out waiting for %s", want)
		}
	}
}

// splitWriteConn models a real socket whose Write may be split across
// several underlying writes: it forwards a few bytes at a time and yields
// between chunks. A bare net.Pipe cannot catch interleaving because it
// serializes each whole Write itself. entered is touched without a lock on
// purpose: only Connection's own write lock may serialize Write calls, so
// under -race any overlap here is the bug this test guards against, and
// overlapped chunks also garble the frames the reader decodes.
type splitWriteConn struct {
	net.Conn
	entered int
}

func (c *splitWriteConn) Write(line []byte) (int, error) {
	c.entered++
	written := 0
	for len(line) > 0 {
		step := min(3, len(line))
		chunk := line[:step]
		for len(chunk) > 0 {
			n, err := c.Conn.Write(chunk)
			written += n
			chunk = chunk[n:]
			if err != nil {
				return written, err
			}
		}
		line = line[step:]
		runtime.Gosched()
	}
	return written, nil
}

func TestSendAndSendBytesDoNotInterleave(t *testing.T) {
	hostSide, appConn := net.Pipe()
	defer appConn.Close()
	defer hostSide.Close()
	split := &splitWriteConn{Conn: hostSide}
	conn := NewConnection(split)

	const writers = 8
	const perWriter = 100
	const total = writers * perWriter

	// The reader decodes every line and reports parse failures instead of
	// dropping them, so an interleaved frame cannot hide.
	type result struct {
		n   int
		bad string
	}
	results := make(chan result, total)
	go func() {
		scanner := ScanLines(appConn)
		for scanner.Scan() {
			line := append([]byte(nil), scanner.Bytes()...)
			var message Message
			if err := json.Unmarshal(line, &message); err != nil {
				results <- result{bad: fmt.Sprintf("%v in %q", err, line)}
				continue
			}
			n, ok := message["n"].(float64)
			if !ok {
				results <- result{bad: fmt.Sprintf("no n in %q", line)}
				continue
			}
			results <- result{n: int(n)}
		}
		if err := scanner.Err(); err != nil {
			results <- result{bad: err.Error()}
		}
	}()

	var wg sync.WaitGroup
	for w := 0; w < writers; w++ {
		wg.Add(1)
		go func(w int) {
			defer wg.Done()
			for i := 0; i < perWriter; i++ {
				n := w*perWriter + i
				if i%2 == 0 {
					conn.Send(Message{"n": n})
					continue
				}
				line, err := EncodeLine(Message{"n": n})
				if err != nil {
					t.Errorf("EncodeLine: %v", err)
					return
				}
				conn.SendBytes(line)
			}
		}(w)
	}
	wg.Wait()

	seen := make(map[int]int, total)
	var firstBad string
	badCount := 0
	timeout := time.After(10 * time.Second)
	for received := 0; received < total; received++ {
		select {
		case got := <-results:
			if got.bad != "" {
				badCount++
				if firstBad == "" {
					firstBad = got.bad
				}
				continue
			}
			seen[got.n]++
		case <-timeout:
			t.Fatalf("timed out after %d/%d lines: bad=%d (%s)", received, total, badCount, firstBad)
		}
	}
	if badCount > 0 {
		t.Fatalf("%d unparseable lines, first: %s", badCount, firstBad)
	}
	for n := 0; n < total; n++ {
		if seen[n] != 1 {
			t.Fatalf("n=%d arrived %d times, want 1", n, seen[n])
		}
	}
	if split.entered != total {
		t.Fatalf("conn saw %d writes, want %d", split.entered, total)
	}
}

func TestConnectionFirstTimesOut(t *testing.T) {
	hostSide, appConn := net.Pipe()
	defer appConn.Close()
	defer hostSide.Close()
	conn := NewConnection(hostSide)
	if _, status := conn.First(10 * time.Millisecond); status != FirstTimeout {
		t.Fatalf("got %v, want a timeout", status)
	}
}

func TestConnectionFirstSeesHangUp(t *testing.T) {
	hostSide, appConn := net.Pipe()
	conn := NewConnection(hostSide)
	_ = appConn.Close()
	if _, status := conn.First(time.Second); status != FirstClosed {
		t.Fatalf("got %v, want closed", status)
	}
}
