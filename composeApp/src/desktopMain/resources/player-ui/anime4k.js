(() => {
  const anime4kButton = document.getElementById("anime4kButton");
  const anime4kLabel = document.getElementById("anime4kLabel");
  const anime4kOptionList = document.getElementById("anime4kOptionList");
  const anime4kTierBadge = document.getElementById("anime4kTierBadge");

  const anime4kState = () => {
    const raw = typeof state !== "undefined" && state && state.anime4k;
    return raw && typeof raw === "object" ? raw : null;
  };

  window.syncAnime4kChrome = () => {
    if (!anime4kButton) return;
    const info = anime4kState();
    const supported = Boolean(info && info.supported);
    anime4kButton.hidden = !supported;
    if (!supported) return;

    const selectedMode = Number(info.selectedMode) || 0;
    const modes = Array.isArray(info.modes) ? info.modes : [];
    const active = modes.find(m => Number(m.id) === selectedMode);
    const shortLabel = selectedMode === 0
      ? "Off"
      : `${active ? active.shortLabel : "On"}`;
    const buttonText = selectedMode === 0 ? "Anime4K: Off" : `Anime4K ${shortLabel}`;
    if (anime4kLabel) {
      anime4kLabel.textContent = buttonText;
    }
    anime4kButton.setAttribute("aria-label", buttonText);
    anime4kButton.setAttribute("title", active ? active.title : "Anime4K");
  };

  window.renderAnime4kModal = () => {
    if (!anime4kOptionList) return;
    anime4kOptionList.textContent = "";
    const info = anime4kState();
    if (!info || !info.supported) return;

    if (anime4kTierBadge) {
      const tierText = info.activeTierLabel || (info.activeTier === "LOW" ? "Fast" : "HQ");
      anime4kTierBadge.textContent = tierText;
    }

    const selectedMode = Number(info.selectedMode) || 0;
    const modes = Array.isArray(info.modes) ? info.modes : [];
    modes.forEach(mode => {
      const modeId = Number(mode.id) || 0;
      const isSelected = modeId === selectedMode;
      const row = document.createElement("button");
      row.type = "button";
      row.className = `track-row${isSelected ? " selected" : ""}`;
      row.addEventListener("click", event => {
        event.stopPropagation();
        state.anime4k = {
          ...info,
          selectedMode: modeId,
        };
        send("setAnime4kMode", modeId);
        if (typeof showPlayerToast === "function") {
          showPlayerToast(`Anime4K: ${mode.title || "Off"}`);
        }
        window.syncAnime4kChrome();
        window.renderAnime4kModal();
        window.setTimeout(() => {
          if (typeof closePlayerModal === "function") closePlayerModal();
        }, 120);
      });

      const copy = document.createElement("span");
      copy.className = "anime4k-mode-row";
      const titleEl = document.createElement("span");
      titleEl.className = "track-label";
      titleEl.textContent = mode.title || mode.shortLabel || String(modeId);
      copy.appendChild(titleEl);
      if (mode.description) {
        const descEl = document.createElement("span");
        descEl.className = "anime4k-mode-desc";
        descEl.textContent = mode.description;
        copy.appendChild(descEl);
      }

      row.appendChild(copy);
      if (typeof buildCheckIcon === "function") {
        row.appendChild(buildCheckIcon());
      }
      anime4kOptionList.appendChild(row);
    });
  };
})();
