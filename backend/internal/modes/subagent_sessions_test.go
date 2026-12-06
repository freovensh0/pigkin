package modes

import (
	"fmt"
	"os"
	"path/filepath"
	"runtime"
	"strings"
	"testing"
	"time"

	"github.com/freovensh0/pigkin/backend/internal/host"
)

// writeSubagent writes a subagent transcript of the session at parentPath the
// way the Pigkin subagents extension saves one, started at created.
func writeSubagent(t *testing.T, parentPath, childID, created string, link host.Message, messages int) string {
	t.Helper()
	id := sessionID(parentPath)
	if id == "" {
		t.Fatalf("%s has no session header", parentPath)
	}
	dir := filepath.Join(filepath.Dir(parentPath), "subagents", id)
	if err := os.MkdirAll(dir, 0o755); err != nil {
		t.Fatal(err)
	}
	stamp := strings.NewReplacer(":", "-", ".", "-").Replace(created)
	path := filepath.Join(dir, stamp+"_"+childID+".jsonl")
	lines := []any{
		host.Message{"type": "session", "version": 3, "id": childID, "timestamp": created, "cwd": "/", "parentSession": parentPath},
		host.Message{"type": "custom", "customType": subagentEntryType, "id": "c0", "parentId": nil, "timestamp": created, "data": link},
	}
	for index := 0; index < messages; index++ {
		var parent any
		if index == 0 {
			parent = "c0"
		} else {
			parent = fmt.Sprintf("e%d", index-1)
		}
		lines = append(lines, host.Message{
			"type": "message", "id": fmt.Sprintf("e%d", index), "parentId": parent,
			"timestamp": created, "message": host.Message{"role": "user", "content": "hello"},
		})
	}
	writeLines(t, path, lines)
	return path
}

func TestSubagentSessionsListsTranscripts(t *testing.T) {
	env := testEnv(t)
	parent := writeSession(t, env, env.Home, "parent", []host.Message{testUser, testAid})
	later := writeSubagent(t, parent, "s2", "2026-10-12T00:00:03.000Z",
		host.Message{"agent": "Explore", "description": "task s2", "task": "Do s2", "toolCallId": "call_s2"}, 1)
	earlier := writeSubagent(t, parent, "s1", "2026-10-12T00:00:02.000Z",
		host.Message{"agent": "Explore", "description": "task s1", "task": "Do s1", "toolCallId": "call_s1"}, 2)

	data := opData(t, runOp(t, env, "subagent_sessions", host.Message{"path": parent}))
	sessions := data["sessions"].([]host.Message)
	if len(sessions) != 2 {
		t.Fatalf("sessions = %v", sessions)
	}
	wantCreated := []int64{
		time.Date(2026, 10, 12, 0, 0, 2, 0, time.UTC).UnixMilli(),
		time.Date(2026, 10, 12, 0, 0, 3, 0, time.UTC).UnixMilli(),
	}
	wantPaths := []string{earlier, later}
	wantLinks := []host.Message{
		{"toolCallId": "call_s1", "agent": "Explore", "description": "task s1"},
		{"toolCallId": "call_s2", "agent": "Explore", "description": "task s2"},
	}
	wantCounts := []int{2, 1}
	for index, session := range sessions {
		if got := session["path"]; got != wantPaths[index] {
			t.Fatalf("sessions[%d].path = %v, want %v", index, got, wantPaths[index])
		}
		for key, want := range wantLinks[index] {
			if got := session[key]; got != want {
				t.Fatalf("sessions[%d][%s] = %v, want %v", index, key, got, want)
			}
		}
		if got := session["created"]; got != wantCreated[index] {
			t.Fatalf("sessions[%d].created = %v (%T), want %v", index, got, got, wantCreated[index])
		}
		modified, ok := session["modified"].(int64)
		if !ok || modified <= 0 {
			t.Fatalf("sessions[%d].modified = %v (%T), want a positive timestamp", index, session["modified"], session["modified"])
		}
		if got := session["messageCount"]; got != wantCounts[index] {
			t.Fatalf("sessions[%d].messageCount = %v, want %v", index, got, wantCounts[index])
		}
	}
}

func TestSubagentSessionsSkipsFilesThatAreNotTranscripts(t *testing.T) {
	env := testEnv(t)
	parent := writeSession(t, env, env.Home, "parent", []host.Message{testUser})
	folder := filepath.Join(filepath.Dir(parent), "subagents", "parent")
	if err := os.MkdirAll(filepath.Join(folder, "nested.jsonl"), 0o755); err != nil {
		t.Fatal(err)
	}
	writeLines(t, filepath.Join(folder, "no-header.jsonl"), []any{
		host.Message{"type": "message", "message": testUser},
	})
	writeLines(t, filepath.Join(folder, "no-link.jsonl"), []any{
		host.Message{"type": "session", "version": 3, "id": "s1", "timestamp": "2026-10-12T00:00:02.000Z", "cwd": env.Home},
		host.Message{"type": "message", "message": testUser},
	})

	data := opData(t, runOp(t, env, "subagent_sessions", host.Message{"path": parent}))
	sessions, ok := data["sessions"].([]host.Message)
	if !ok || sessions == nil || len(sessions) != 0 {
		t.Fatalf("sessions = %#v, want an empty non-nil list", data["sessions"])
	}
}

func TestSubagentSessionsMissingFolderIsEmpty(t *testing.T) {
	env := testEnv(t)
	parent := writeSession(t, env, env.Home, "parent", []host.Message{testUser, testAid})

	result := runOp(t, env, "subagent_sessions", host.Message{"path": parent})
	data := opData(t, result)
	if sessions, ok := data["sessions"].([]host.Message); !ok || sessions == nil || len(sessions) != 0 {
		t.Fatalf("sessions = %#v, want an empty non-nil list", data["sessions"])
	}
}

func TestSubagentSessionsRefusesAPathOutsideSessions(t *testing.T) {
	env := testEnv(t)
	if err := os.MkdirAll(filepath.Join(env.ConfigDir, "sessions"), 0o755); err != nil {
		t.Fatal(err)
	}
	outside := filepath.Join(t.TempDir(), "parent.jsonl")
	writeLines(t, outside, []any{
		host.Message{"type": "session", "version": 3, "id": "parent", "timestamp": "2026-10-12T00:00:00.000Z", "cwd": env.Home},
	})

	result := runOp(t, env, "subagent_sessions", host.Message{"path": outside})
	if result["ok"] != false || opCode(result) != "outside_sessions" {
		t.Fatalf("outside path: %v", result)
	}
}

func TestSubagentSessionsRefusesASymlinkedFolder(t *testing.T) {
	if runtime.GOOS != "linux" {
		t.Skip("symlinked folders are only tested on Linux")
	}
	env := testEnv(t)
	parent := writeSession(t, env, env.Home, "parent", []host.Message{testUser})
	outside := filepath.Join(env.ConfigDir, "elsewhere", "parent")
	if err := os.MkdirAll(outside, 0o755); err != nil {
		t.Fatal(err)
	}
	if err := os.WriteFile(filepath.Join(outside, "child.jsonl"), []byte("{}\n"), 0o644); err != nil {
		t.Fatal(err)
	}
	subagents := filepath.Join(filepath.Dir(parent), "subagents")
	if err := os.MkdirAll(subagents, 0o755); err != nil {
		t.Fatal(err)
	}
	if err := os.Symlink(outside, filepath.Join(subagents, "parent")); err != nil {
		t.Skip("symlinks unsupported:", err)
	}

	result := runOp(t, env, "subagent_sessions", host.Message{"path": parent})
	if result["ok"] != false || opCode(result) != "outside_sessions" {
		t.Fatalf("symlinked folder: %v", result)
	}
}
