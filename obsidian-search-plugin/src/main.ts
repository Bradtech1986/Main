import { App, Modal, Notice, Plugin, PluginSettingTab, Setting } from "obsidian";
import { ask, DEFAULT_MODEL } from "./ask";
import { loadVault } from "./indexer";
import { search } from "./search";

interface VaultSearchSettings {
  apiKey: string;
  model: string;
  effort: "low" | "medium" | "high" | "xhigh" | "max";
  topK: number;
}

const DEFAULT_SETTINGS: VaultSearchSettings = {
  apiKey: "",
  model: DEFAULT_MODEL,
  effort: "medium",
  topK: 8,
};

export default class VaultSearchPlugin extends Plugin {
  settings: VaultSearchSettings = DEFAULT_SETTINGS;

  async onload() {
    await this.loadSettings();

    this.addRibbonIcon("search", "Ask your vault", () => {
      new AskModal(this.app, this).open();
    });

    this.addCommand({
      id: "ask-vault",
      name: "Ask your vault a question",
      callback: () => {
        new AskModal(this.app, this).open();
      },
    });

    this.addSettingTab(new VaultSearchSettingTab(this.app, this));
  }

  async loadSettings() {
    this.settings = Object.assign({}, DEFAULT_SETTINGS, await this.loadData());
  }

  async saveSettings() {
    await this.saveData(this.settings);
  }
}

class AskModal extends Modal {
  plugin: VaultSearchPlugin;
  private questionEl!: HTMLTextAreaElement;
  private askButton!: HTMLButtonElement;
  private statusEl!: HTMLDivElement;
  private answerEl!: HTMLDivElement;
  private sourcesEl!: HTMLDivElement;

  constructor(app: App, plugin: VaultSearchPlugin) {
    super(app);
    this.plugin = plugin;
  }

  onOpen() {
    const { contentEl } = this;
    contentEl.addClass("vault-search-modal");
    contentEl.createEl("h2", { text: "Ask your vault" });

    if (!this.plugin.settings.apiKey) {
      contentEl.createEl("p", {
        text: "Set your Anthropic API key first: Settings → Vault Search (Ask Claude).",
        cls: "vault-search-warning",
      });
    }

    this.questionEl = contentEl.createEl("textarea", {
      attr: { placeholder: "What did I decide about...?", rows: "3" },
      cls: "vault-search-input",
    });

    const buttonRow = contentEl.createDiv({ cls: "vault-search-button-row" });
    this.askButton = buttonRow.createEl("button", { text: "Ask", cls: "mod-cta" });
    this.askButton.addEventListener("click", () => void this.handleAsk());
    this.questionEl.addEventListener("keydown", (evt: KeyboardEvent) => {
      if (evt.key === "Enter" && (evt.metaKey || evt.ctrlKey)) {
        evt.preventDefault();
        void this.handleAsk();
      }
    });

    this.statusEl = contentEl.createDiv({ cls: "vault-search-status" });
    this.answerEl = contentEl.createDiv({ cls: "vault-search-answer" });
    this.sourcesEl = contentEl.createDiv({ cls: "vault-search-sources" });

    this.questionEl.focus();
  }

  async handleAsk() {
    const question = this.questionEl.value.trim();
    if (!question) return;
    if (!this.plugin.settings.apiKey) {
      new Notice("Set your Anthropic API key in this plugin's settings first.");
      return;
    }

    this.askButton.disabled = true;
    this.statusEl.setText("Searching your vault...");
    this.answerEl.setText("");
    this.sourcesEl.setText("");

    try {
      const chunks = await loadVault(this.app);
      const scored = search(chunks, question, this.plugin.settings.topK);
      this.statusEl.setText("Asking Claude...");
      const answer = await ask(
        this.plugin.settings.apiKey,
        question,
        scored,
        this.plugin.settings.model,
        this.plugin.settings.effort
      );
      this.statusEl.setText("");
      this.answerEl.setText(answer);
      if (scored.length > 0) {
        const uniquePaths = Array.from(new Set(scored.map((sc) => sc.chunk.path)));
        this.sourcesEl.setText("Sources: " + uniquePaths.join(", "));
      }
    } catch (e) {
      this.statusEl.setText(`Error: ${e instanceof Error ? e.message : String(e)}`);
    } finally {
      this.askButton.disabled = false;
    }
  }

  onClose() {
    this.contentEl.empty();
  }
}

class VaultSearchSettingTab extends PluginSettingTab {
  plugin: VaultSearchPlugin;

  constructor(app: App, plugin: VaultSearchPlugin) {
    super(app, plugin);
    this.plugin = plugin;
  }

  display(): void {
    const { containerEl } = this;
    containerEl.empty();

    containerEl.createEl("h2", { text: "Vault Search settings" });

    new Setting(containerEl)
      .setName("Anthropic API key")
      .setDesc(
        "Your Claude API key. Stored locally on this device (in this vault's plugin data) - sent only to api.anthropic.com."
      )
      .addText((text) => {
        text
          .setPlaceholder("sk-ant-...")
          .setValue(this.plugin.settings.apiKey)
          .onChange(async (value) => {
            this.plugin.settings.apiKey = value.trim();
            await this.plugin.saveSettings();
          });
        text.inputEl.type = "password";
      });

    new Setting(containerEl)
      .setName("Model")
      .setDesc("Claude model ID to use for answering.")
      .addText((text) =>
        text.setValue(this.plugin.settings.model).onChange(async (value) => {
          this.plugin.settings.model = value.trim() || DEFAULT_SETTINGS.model;
          await this.plugin.saveSettings();
        })
      );

    new Setting(containerEl)
      .setName("Thinking effort")
      .setDesc("Higher effort can give better answers on hard questions, at higher cost.")
      .addDropdown((dropdown) =>
        dropdown
          .addOptions({ low: "Low", medium: "Medium", high: "High", xhigh: "X-High", max: "Max" })
          .setValue(this.plugin.settings.effort)
          .onChange(async (value) => {
            this.plugin.settings.effort = value as VaultSearchSettings["effort"];
            await this.plugin.saveSettings();
          })
      );

    new Setting(containerEl)
      .setName("Notes per answer")
      .setDesc("How many note excerpts to send to Claude as context (more = broader but pricier).")
      .addSlider((slider) =>
        slider
          .setLimits(3, 20, 1)
          .setValue(this.plugin.settings.topK)
          .setDynamicTooltip()
          .onChange(async (value) => {
            this.plugin.settings.topK = value;
            await this.plugin.saveSettings();
          })
      );
  }
}
