package modes

import (
	"encoding/json"
	"errors"
	"io/fs"
	"os"
	"path/filepath"
	"sort"
	"strings"

	"github.com/freovensh0/pigkin/backend/internal/host"
)

// subagentEntryType is the custom entry the Pigkin subagents extension writes
// into each transcript, linking it to the parent's call.
const subagentEntryType = "pigkin-subagent"

// describeSubagent reports what one transcript says about its run, or false
// when it is not a subagent's.
func describeSubagent(path string) (host.Message, bool) {
	file, err := os.Open(path)
	if err != nil {
		return nil, false
	}
	defer file.Close()
	info, err := file.Stat()
	if err != nil {
		return nil, false
	}
	var header, link map[string]any
	messageCount := 0
	scanner := host.ScanLines(file)
	for scanner.Scan() {
		var decoded any
		if json.Unmarshal(scanner.Bytes(), &decoded) != nil {
			continue
		}
		entry, ok := decoded.(map[string]any)
		if !ok {
			continue
		}
		if header == nil {
			if entry["type"] != "session" {
				return nil, false
			}
			header = entry
			continue
		}
		switch entry["type"] {
		case "message":
			messageCount++
		case "custom":
			if link == nil && entry["customType"] == subagentEntryType {
				if data, ok := entry["data"].(map[string]any); ok {
					link = data
				}
			}
		}
	}
	if scanner.Err() != nil || header == nil || link == nil {
		return nil, false
	}
	var created any
	if stamp, ok := entryTimeValue(header["timestamp"]); ok {
		created = int64(stamp)
	}
	return host.Message{
		"path":         path,
		"toolCallId":   stringOrNil(link["toolCallId"]),
		"agent":        stringOrNil(link["agent"]),
		"description":  stringOrNil(link["description"]),
		"created":      created,
		"modified":     info.ModTime().UnixMilli(),
		"messageCount": messageCount,
	}, true
}

func stringOrNil(value any) any {
	if text, ok := value.(string); ok {
		return text
	}
	return nil
}

// subagentSessionsOp lists the subagent transcripts of one session, oldest
// first; none when it has no session header.
func subagentSessionsOp(ctx *Context) (host.Message, error) {
	path, err := stringParam(ctx.Params, "path")
	if err != nil {
		return nil, err
	}
	parent, err := sessionFile(ctx.Env.ConfigDir, path)
	if err != nil {
		return nil, err
	}
	id := sessionID(parent)
	if id == "" {
		return host.Message{"sessions": []host.Message{}}, nil
	}
	subagents := subagentFolder(parent, id)
	if subagents == "" {
		return host.Message{"sessions": []host.Message{}}, nil
	}
	folder, err := containedFolder(ctx.Env.ConfigDir, subagents)
	if err != nil {
		return nil, err
	}
	if folder == "" {
		return host.Message{"sessions": []host.Message{}}, nil
	}
	entries, err := os.ReadDir(folder)
	if err != nil {
		if errors.Is(err, fs.ErrNotExist) {
			return host.Message{"sessions": []host.Message{}}, nil
		}
		return nil, err
	}
	sessions := []host.Message{}
	for _, entry := range entries {
		if entry.IsDir() || !strings.HasSuffix(entry.Name(), ".jsonl") {
			continue
		}
		if described, ok := describeSubagent(filepath.Join(folder, entry.Name())); ok {
			sessions = append(sessions, described)
		}
	}
	sort.SliceStable(sessions, func(i, j int) bool {
		left, _ := sessions[i]["created"].(int64)
		right, _ := sessions[j]["created"].(int64)
		return left < right
	})
	return host.Message{"sessions": sessions}, nil
}
