package modes

import (
	"errors"
	"os"
	"path/filepath"
	"testing"

	"github.com/freovensh0/pigkin/backend/internal/host"
)

// failSettingsWrites makes the next settings writes fail, as a full disk would,
// so a save that already wrote models.json has to roll it back.
func failSettingsWrites(t *testing.T) {
	t.Helper()
	settingsWriteHook = func() error { return errors.New("disk full") }
	t.Cleanup(func() { settingsWriteHook = nil })
}

func readBytes(t *testing.T, path string) []byte {
	t.Helper()
	data, err := os.ReadFile(path)
	if err != nil {
		t.Fatal(err)
	}
	return data
}

func TestProviderSaveRestoresModelsWhenSettingsFail(t *testing.T) {
	params := host.Message{
		"id": "my-llm", "baseUrl": "http://x/v1", "api": "openai-completions", "apiKey": "k",
		"models": []any{host.Message{"id": "m1"}},
	}
	settings := host.Message{"enabledModels": []any{"zai/existing"}}

	t.Run("existing file", func(t *testing.T) {
		env := testEnv(t)
		modelsPath := filepath.Join(env.ConfigDir, "models.json")
		writeJSON(t, modelsPath, host.Message{
			"providers": host.Message{
				"existing": host.Message{"baseUrl": "http://x/v1", "api": "openai-completions", "apiKey": "k"},
			},
		})
		writeJSON(t, filepath.Join(env.ConfigDir, "settings.json"), settings)
		original := readBytes(t, modelsPath)

		failSettingsWrites(t)
		result := runOp(t, env, "provider_save", params)
		if result["ok"] == true {
			t.Fatalf("provider_save succeeded despite the settings failure: %v", result)
		}
		if got := readBytes(t, modelsPath); string(got) != string(original) {
			t.Fatalf("models.json = %s, want the original %s", got, original)
		}
	})

	t.Run("missing file", func(t *testing.T) {
		env := testEnv(t)
		modelsPath := filepath.Join(env.ConfigDir, "models.json")
		writeJSON(t, filepath.Join(env.ConfigDir, "settings.json"), settings)

		failSettingsWrites(t)
		result := runOp(t, env, "provider_save", params)
		if result["ok"] == true {
			t.Fatalf("provider_save succeeded despite the settings failure: %v", result)
		}
		if _, err := os.Stat(modelsPath); !os.IsNotExist(err) {
			t.Fatalf("models.json exists after the rollback: %v", err)
		}
	})
}

func TestSubscriptionSaveRestoresModelsWhenSettingsFail(t *testing.T) {
	env := testEnv(t)
	modelsPath := filepath.Join(env.ConfigDir, "models.json")
	writeJSON(t, modelsPath, host.Message{
		"providers": host.Message{
			"existing": host.Message{"baseUrl": "http://x/v1", "api": "openai-completions", "apiKey": "k"},
		},
	})
	writeJSON(t, filepath.Join(env.ConfigDir, "settings.json"), host.Message{
		"enabledModels": []any{"zai/existing"},
	})
	original := readBytes(t, modelsPath)

	failSettingsWrites(t)
	result := runOp(t, env, "subscription_save", host.Message{
		"providerId": "zai",
		"enabled":    []any{"my-new-model"},
		"models":     []any{host.Message{"id": "my-new-model", "reasoning": true, "contextWindow": 16384}},
	})
	if result["ok"] == true {
		t.Fatalf("subscription_save succeeded despite the settings failure: %v", result)
	}
	if got := readBytes(t, modelsPath); string(got) != string(original) {
		t.Fatalf("models.json = %s, want the original %s", got, original)
	}
}

func TestLocalModelsSyncRestoresModelsWhenSettingsFail(t *testing.T) {
	env := testEnv(t)
	modelsPath := filepath.Join(env.ConfigDir, "models.json")
	writeJSON(t, modelsPath, host.Message{
		"providers": host.Message{
			"existing": host.Message{"baseUrl": "http://x/v1", "api": "openai-completions", "apiKey": "k"},
		},
	})
	writeJSON(t, filepath.Join(env.ConfigDir, "settings.json"), host.Message{})
	original := readBytes(t, modelsPath)

	failSettingsWrites(t)
	result := runOp(t, env, "local_models_sync", host.Message{
		"baseUrl": "http://127.0.0.1:8080/v1", "apiKey": "dummy",
		"models": []any{host.Message{"id": "local-1", "contextWindow": 16384, "maxTokens": 4096}},
	})
	if result["ok"] == true {
		t.Fatalf("local_models_sync succeeded despite the settings failure: %v", result)
	}
	if got := readBytes(t, modelsPath); string(got) != string(original) {
		t.Fatalf("models.json = %s, want the original %s", got, original)
	}
}
