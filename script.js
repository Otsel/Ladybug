// Theme switcher (Light / Espresso Dark) with localStorage + system preference
(function () {
  const root = document.documentElement;
  const toggleBtn = document.getElementById("themeToggle");
  const sunIcon = document.getElementById("iconSun");
  const moonIcon = document.getElementById("iconMoon");

  function applyTheme(theme) {
    root.setAttribute("data-theme", theme);
    if (sunIcon && moonIcon) {
      sunIcon.style.display = theme === "dark" ? "block" : "none";
      moonIcon.style.display = theme === "dark" ? "none" : "block";
    }
    if (toggleBtn) {
      toggleBtn.setAttribute(
        "aria-label",
        theme === "dark" ? "Switch to light theme" : "Switch to dark theme"
      );
    }
  }

  const saved = localStorage.getItem("ladybug-theme");
  const prefersDark =
    window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
  applyTheme(saved || (prefersDark ? "dark" : "light"));

  if (toggleBtn) {
    toggleBtn.addEventListener("click", function () {
      const next = root.getAttribute("data-theme") === "dark" ? "light" : "dark";
      localStorage.setItem("ladybug-theme", next);
      applyTheme(next);
    });
  }

  // Interactive Cycle Phase Explorer
  const phaseData = {
    menstrual: {
      badge: "Typically Days 1–5",
      badgeBg: "var(--crimson-soft)",
      badgeColor: "var(--crimson-on-soft)",
      title: "Menstrual Phase",
      summary:
        "Hormones reset to baseline as your cycle begins. Ladybug emphasizes gentle recovery, hydration, and nutrient-dense meals.",
      bullets: [
        ["Energy & Training:", " Favor restorative movement, mobility, walking, and lighter sessions as needed."],
        ["Nutrition Focus:", " Pair iron-rich proteins with vitamin C and steady hydration to support recovery."],
        ["Scale Perspective:", " Water weight from the prior phase often releases naturally over these days."]
      ],
      budgetLabel: "Example Daily Target (Lose 0.5 lb/wk)",
      budgetValue: "1,895 kcal",
      budgetNote: "Gentle deficit with optional 1-tap Recovery Day maintenance whenever you need extra rest.",
      protein: "105g",
      carbs: "241g",
      fats: "57g"
    },
    follicular: {
      badge: "Typically Days 6–12",
      badgeBg: "var(--sage-soft)",
      badgeColor: "var(--sage-on-soft)",
      title: "Follicular Phase",
      summary:
        "Rising estrogen brings clearer focus, steadier appetite, and stronger workout recovery—an ideal window for consistent goal momentum.",
      bullets: [
        ["Energy & Training:", " Great time for progressive strength training, intervals, and new personal bests."],
        ["Nutrition Focus:", " Keep protein high and leverage steady carb tolerance around workouts."],
        ["Cycle Forecast:", " Ladybug projects your upcoming ovulatory and luteal windows automatically."]
      ],
      budgetLabel: "Example Daily Target (Lose 0.5 lb/wk)",
      budgetValue: "1,895 kcal",
      budgetNote: "Focused -250 kcal adjustment while keeping protein and essential dietary fats protected.",
      protein: "105g",
      carbs: "241g",
      fats: "57g"
    },
    ovulatory: {
      badge: "Typically Days 13–15",
      badgeBg: "var(--amber-soft)",
      badgeColor: "var(--amber-on-soft)",
      title: "Ovulatory Phase",
      summary:
        "Peak estrogen and an LH surge often bring your highest confidence, social drive, and peak training output.",
      bullets: [
        ["Energy & Training:", " Harness peak strength and endurance while staying mindful of warm-ups and joint stability."],
        ["Nutrition Focus:", " Support high-output sessions with balanced carbs, fiber, and steady protein."],
        ["Health Connect Ready:", " Reads ovulation tests and basal body temperature shifts from apps like Natural Cycles."]
      ],
      budgetLabel: "Example Daily Target (Lose 0.5 lb/wk)",
      budgetValue: "1,895 kcal",
      budgetNote: "Consistent target calibrated to your metrics, activity level, and selected weekly pace.",
      protein: "105g",
      carbs: "241g",
      fats: "57g"
    },
    luteal: {
      badge: "Typically Days 16–28",
      badgeBg: "var(--plum-soft)",
      badgeColor: "var(--plum-on-soft)",
      title: "Luteal Phase",
      summary:
        "Progesterone rises along with basal body temperature and metabolic demand. Hunger and fatigue often increase toward the end of the cycle.",
      bullets: [
        ["Luteal Maintenance:", " Opt in to pause deficits automatically and shift cleanly to maintenance calories."],
        ["Nutrition Focus:", " Prioritize slow-digesting complex carbs, magnesium-rich foods, and consistent protein."],
        ["Calm Trends:", " Weekly weight averages smooth out temporary progesterone-driven water retention."]
      ],
      budgetLabel: "Luteal Maintenance Active",
      budgetValue: "2,145 kcal",
      budgetNote: "Automatically shifts +250 kcal back to estimated maintenance to support mood and recovery.",
      protein: "105g",
      carbs: "287g",
      fats: "64g"
    }
  };

  const tabs = document.querySelectorAll(".phase-tab");
  const badgeEl = document.getElementById("phaseBadge");
  const titleEl = document.getElementById("phaseTitle");
  const summaryEl = document.getElementById("phaseSummary");
  const bulletsEl = document.getElementById("phaseBullets");
  const budgetLabelEl = document.getElementById("phaseBudgetLabel");
  const budgetValEl = document.getElementById("phaseBudgetValue");
  const budgetNoteEl = document.getElementById("phaseBudgetNote");
  const macroP = document.getElementById("macroP");
  const macroC = document.getElementById("macroC");
  const macroF = document.getElementById("macroF");

  function selectPhase(key) {
    const info = phaseData[key];
    if (!info || !titleEl) return;

    tabs.forEach(function (t) {
      const isMatch = t.dataset.phase === key;
      t.classList.toggle("active", isMatch);
      t.setAttribute("aria-selected", isMatch ? "true" : "false");
    });

    badgeEl.textContent = info.badge;
    badgeEl.style.background = info.badgeBg;
    badgeEl.style.color = info.badgeColor;
    titleEl.textContent = info.title;
    summaryEl.textContent = info.summary;
    budgetLabelEl.textContent = info.budgetLabel;
    budgetValEl.textContent = info.budgetValue;
    budgetNoteEl.textContent = info.budgetNote;
    macroP.textContent = info.protein;
    macroC.textContent = info.carbs;
    macroF.textContent = info.fats;

    bulletsEl.innerHTML = "";
    info.bullets.forEach(function (pair) {
      const li = document.createElement("li");
      const strong = document.createElement("strong");
      strong.textContent = pair[0];
      li.appendChild(strong);
      li.appendChild(document.createTextNode(pair[1]));
      bulletsEl.appendChild(li);
    });
  }

  tabs.forEach(function (tab) {
    tab.addEventListener("click", function () {
      selectPhase(tab.dataset.phase);
    });
  });

  if (tabs.length) {
    selectPhase("luteal");
  }

  // Screenshot Lightbox
  const lightbox = document.getElementById("lightbox");
  const lightboxImg = document.getElementById("lightboxImg");
  const lightboxTitle = document.getElementById("lightboxTitle");
  const lightboxDesc = document.getElementById("lightboxDesc");
  const lightboxClose = document.getElementById("lightboxClose");

  document.querySelectorAll(".shot-card").forEach(function (card) {
    card.addEventListener("click", function () {
      const img = card.querySelector("img");
      const heading = card.querySelector("h3");
      const desc = card.querySelector("p");
      if (!lightbox || !img) return;
      lightboxImg.src = img.src;
      lightboxImg.alt = img.alt;
      lightboxTitle.textContent = heading ? heading.textContent : "";
      lightboxDesc.textContent = desc ? desc.textContent : "";
      lightbox.classList.add("open");
      lightbox.setAttribute("aria-hidden", "false");
    });
  });

  function closeLightbox() {
    if (!lightbox) return;
    lightbox.classList.remove("open");
    lightbox.setAttribute("aria-hidden", "true");
  }

  if (lightboxClose) {
    lightboxClose.addEventListener("click", closeLightbox);
  }
  if (lightbox) {
    lightbox.addEventListener("click", function (e) {
      if (e.target === lightbox) closeLightbox();
    });
  }
  document.addEventListener("keydown", function (e) {
    if (e.key === "Escape") closeLightbox();
  });
})();
