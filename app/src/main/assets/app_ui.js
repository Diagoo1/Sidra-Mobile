// SIDRA Mobile — Refined Liquid Glass UI + Official Phosphor Icons + Professional Remote
(function () {
  const LOGO_SVG = '<svg viewBox="0 0 24 24"><path d="M5 4l14 8-14 8V4z"/><path d="M9.5 12.5c1.5-2 3.5-2.5 5-2"/></svg>';
  const ic = name => (window.phIcon ? window.phIcon(name) : '');
  const chevIcon = () => ic(ar ? 'caret-left' : 'caret-right');
  const backIcon = () => ic(ar ? 'caret-right' : 'caret-left');

  const SURAHS_AR = ['','الفاتحة','البقرة','آل عمران','النساء','المائدة','الأنعام','الأعراف','الأنفال','التوبة','يونس','هود','يوسف','الرعد','إبراهيم','الحجر','النحل','الإسراء','الكهف','مريم','طه','الأنبياء','الحج','المؤمنون','النور','الفرقان','الشعراء','النمل','القصص','العنكبوت','الروم','لقمان','السجدة','الأحزاب','سبأ','فاطر','يس','الصافات','ص','الزمر','غافر','فصلت','الشورى','الزخرف','الدخان','الجاثية','الأحقاف','محمد','الفتح','الحجرات','ق','الذاريات','الطور','النجم','القمر','الرحمن','الواقعة','الحديد','المجادلة','الحشر','الممتحنة','الصف','الجمعة','المنافقون','التغابن','الطلاق','التحريم','الملك','القلم','الحاقة','المعارج','نوح','الجن','المزمل','المدثر','القيامة','الإنسان','المرسلات','النبأ','النازعات','عبس','التكوير','الانفطار','المطففين','الانشقاق','البروج','الطارق','الأعلى','الغاشية','الفجر','البلد','الشمس','الليل','الضحى','الشرح','التين','العلق','القدر','البينة','الزلزلة','العاديات','القارعة','التكاثر','العصر','الهمزة','الفيل','قريش','الماعون','الكوثر','الكافرون','النصر','المسد','الإخلاص','الفلق','الناس'];
  const SURAHS_EN = ['','Al-Fatihah','Al-Baqarah','Aal-E-Imran','An-Nisa','Al-Maidah','Al-Anam','Al-Araf','Al-Anfal','At-Tawbah','Yunus','Hud','Yusuf','Ar-Rad','Ibrahim','Al-Hijr','An-Nahl','Al-Isra','Al-Kahf','Maryam','Ta-Ha','Al-Anbiya','Al-Hajj','Al-Muminun','Al-Nur','Al-Furqan','Ash-Shuara','An-Naml','Al-Qasas','Al-Ankabut','Ar-Rum','Luqman','As-Sajdah','Al-Ahzab','Saba','Fatir','Ya-Sin','As-Saffat','Sad','Az-Zumar','Ghafir','Fussilat','Ash-Shura','Az-Zukhruf','Ad-Dukhan','Al-Jathiyah','Al-Ahqaf','Muhammad','Al-Fath','Al-Hujurat','Qaf','Adh-Dhariyat','At-Tur','An-Najm','Al-Qamar','Ar-Rahman','Al-Waqiah','Al-Hadid','Al-Mujadila','Al-Hashr','Al-Mumtahanah','As-Saff','Al-Jumuah','Al-Munafiqun','At-Taghabun','At-Talaq','At-Tahrim','Al-Mulk','Al-Qalam','Al-Haqqah','Al-Maarij','Nuh','Al-Jinn','Al-Muzzammil','Al-Muddaththir','Al-Qiyamah','Al-Insan','Al-Mursalat','An-Naba','An-Naziat','Abasa','At-Takwir','Al-Infitar','Al-Mutaffifin','Al-Inshiqaq','Al-Buruj','At-Tariq','Al-Ala','Al-Ghashiyah','Al-Fajr','Al-Balad','Ash-Shams','Al-Layl','Ad-Duha','Ash-Sharh','At-Tin','Al-Alaq','Al-Qadr','Al-Bayyinah','Az-Zalzalah','Al-Adiyat','Al-Qariah','At-Takathur','Al-Asr','Al-Humazah','Al-Fil','Quraysh','Al-Maun','Al-Kawthar','Al-Kafirun','An-Nasr','Al-Masad','Al-Ikhlas','Al-Falaq','An-Nas'];

  const DEFAULT_ACCENT = '#DCE1E9';
  const ACCENTS = [
    { hex: '#DCE1E9', ar: 'فضي زجاجي', en: 'Glass Silver' },
    { hex: '#64A8FF', ar: 'أزرق', en: 'Blue' },
    { hex: '#A882F5', ar: 'بنفسجي', en: 'Purple' },
    { hex: '#56CCF2', ar: 'سماوي', en: 'Cyan' },
    { hex: '#4ADE80', ar: 'أخضر', en: 'Green' },
    { hex: '#F472B6', ar: 'وردي', en: 'Pink' },
    { hex: '#FB923C', ar: 'برتقالي', en: 'Orange' },
    { hex: '#F87171', ar: 'أحمر', en: 'Red' }
  ];

  function hexToRgb(hex) {
    const m = /^#?([0-9a-f]{2})([0-9a-f]{2})([0-9a-f]{2})$/i.exec(hex || '');
    return m ? [parseInt(m[1], 16), parseInt(m[2], 16), parseInt(m[3], 16)] : [220, 225, 233];
  }

  let curAccent = DEFAULT_ACCENT;
  try {
    const ls = window.localStorage;
    if (ls) {
      const saved = ls.getItem('sidra_mobile_accent');
      if (/^#[0-9a-fA-F]{6}$/.test(saved || '')) curAccent = saved;
    }
  } catch (e) {}

  function applyAccent(hex, persist) {
    if (!/^#[0-9a-fA-F]{6}$/.test(hex)) hex = DEFAULT_ACCENT;
    curAccent = hex.toUpperCase();
    const [r, g, b] = hexToRgb(curAccent);
    const rs = document.documentElement.style;
    rs.setProperty('--accent', curAccent);
    rs.setProperty('--accent-rgb', r + ',' + g + ',' + b);
    if (persist) {
      try { if (window.localStorage) localStorage.setItem('sidra_mobile_accent', curAccent); } catch (e) {}
    }
    try { if (window.Phone && Phone.setThemeColor) Phone.setThemeColor('#08191e'); } catch (e) {}
  }
  applyAccent(curAccent, false);
  window.setSidraAccent = function (hex) { applyAccent(hex, true); renderMain(); };

  /* ---------------- CUSTOM REMOTE BUTTONS STORAGE (PER-TV) ---------------- */
  const DEFAULT_CUSTOM = [
    { id: 'c_mushaf', labelAr: 'المصحف', labelEn: 'Mushaf', kind: 'sidra', target: 'mushaf', icon: 'book-open-text' },
    { id: 'c_saver', labelAr: 'شاشة التوقف', labelEn: 'Screen Saver', kind: 'sidra', target: 'saver', icon: 'moon-stars' },
    { id: 'c_sources', labelAr: 'المصادر <bdi>HDMI</bdi>', labelEn: 'HDMI Sources', kind: 'sidra', target: 'sources', icon: 'television' },
    { id: 'c_stop', labelAr: 'إيقاف الصوت', labelEn: 'Stop Audio', kind: 'sidra', target: 'stop', icon: 'stop-fill' }
  ];

  function customKey() { return 'sidra_custom_btns_' + (ip || 'default'); }
  function loadCustomBtns() {
    try {
      const raw = window.localStorage ? localStorage.getItem(customKey()) : null;
      if (raw) { const arr = JSON.parse(raw); if (Array.isArray(arr)) return arr; }
    } catch (e) {}
    return DEFAULT_CUSTOM.slice();
  }
  function saveCustomBtns(list) {
    try { if (window.localStorage) localStorage.setItem(customKey(), JSON.stringify(list)); } catch (e) {}
  }

  function runCustomAction(btn, cb) {
    if (navigator.vibrate) navigator.vibrate(10);
    if (btn.kind === 'app') {
      rmAsk('launch', btn.target, r => {
        const ok = Boolean(r && !r.offline && !r.auth);
        toast(ok ? t('تم تشغيل ', 'Launched ') + (btn.labelAr || btn.labelEn) : t('تعذّر تشغيل التطبيق', 'Could not launch app'));
        if (cb) cb(ok);
      });
    } else if (btn.kind === 'radio') {
      rmAsk('radio', String(btn.target), r => {
        const ok = Boolean(r && !r.offline && !r.auth);
        toast(ok ? t('تم تشغيل الإذاعة', 'Radio started') : t('تعذّر التشغيل', 'Failed'));
        if (cb) cb(ok);
      });
    } else if (btn.kind === 'sidra') {
      if (btn.target === 'mushaf') save('quran', { action: 'open_mushaf' }, t('فُتح المصحف', 'Mushaf opened'));
      else if (btn.target === 'saver') save('scenes', { action: 'saver_preview' }, t('بدأت شاشة التوقف', 'Saver started'));
      else if (btn.target === 'sources') save('device', { action: 'open_sources' }, t('فُتحت المصادر', 'Sources opened'));
      else if (btn.target === 'stop') save('quran', { action: 'stop_all' }, t('تم الإيقاف', 'Stopped'));
      if (cb) cb(true);
    }
  }

  let tab = 'home', sub = null, cache = {}, toastTimer = 0;
  const qs = s => document.querySelector(s);

  function toast(msg) {
    const parent = qs('#sgShell') || document.body;
    let el = qs('#sgToast');
    if (!el) { el = document.createElement('div'); el.id = 'sgToast'; parent.appendChild(el); }
    el.textContent = msg; el.className = 'show';
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { el.className = ''; }, 2400);
  }

  function api(domain, body, cb) {
    rmAsk('control:' + domain, body ? JSON.stringify(body) : '', function (r) {
      if (r && r.ok) cache[domain] = r;
      if (cb) cb(r);
    });
  }

  function save(domain, payload, okMsg) {
    api(domain, payload, function (r) {
      if (!r || r.offline) { toast(t('التلفزيون غير متصل', 'TV is offline')); return; }
      if (r.locked) { toast(t('افتح الصلاحية من التلفزيون أولًا', 'Allow editing on TV first')); return; }
      if (r.ok) { toast(okMsg || t('تم الحفظ', 'Saved')); renderMain(); }
    });
  }

  /* ---------------- REFINED COMPONENT BUILDERS ---------------- */
  function makeToggleCard(title, subtitle, on, onClick, iconName) {
    const b = document.createElement('button'); b.className = 'sg-item-card';
    b.innerHTML = (iconName ? '<span class="sg-row-icon">' + ic(iconName) + '</span>' : '') +
      '<div class="sg-row-main"><b>' + title + '</b>' + (subtitle ? '<small>' + subtitle + '</small>' : '') + '</div>' +
      '<div class="sg-switch' + (on ? ' on' : '') + '"></div>';
    b.onclick = onClick;
    return b;
  }

  function makeActionCard(title, subtitle, rightTxt, onClick, iconName) {
    const b = document.createElement('button'); b.className = 'sg-item-card';
    b.innerHTML = (iconName ? '<span class="sg-row-icon">' + ic(iconName) + '</span>' : '') +
      '<div class="sg-row-main"><b>' + title + '</b>' + (subtitle ? '<small>' + subtitle + '</small>' : '') + '</div>' +
      '<span class="sg-chev">' + (rightTxt ? '<span style="font-size:13px;font-weight:600;color:var(--accent)">' + rightTxt + '</span>' : chevIcon()) + '</span>';
    b.onclick = onClick;
    return b;
  }

  function makeSegmentedTrack(title, val, opts, onPick) {
    const wrap = document.createElement('div');
    if (title) {
      const h = document.createElement('div'); h.className = 'sg-sec-title'; h.textContent = title;
      wrap.appendChild(h);
    }
    const track = document.createElement('div'); track.className = 'sg-seg-track';
    opts.forEach(o => {
      const b = document.createElement('button');
      b.className = String(val) === String(o[0]) ? 'on' : '';
      b.innerHTML = '<span>' + o[1] + '</span>';
      b.onclick = () => onPick(o[0]);
      track.appendChild(b);
    });
    wrap.appendChild(track);
    return wrap;
  }

  function makeChipBox(title, val, opts, onPick) {
    const card = document.createElement('div'); card.className = 'sg-chip-box';
    const head = document.createElement('div'); head.className = 'sg-chip-title'; head.textContent = title;
    card.appendChild(head);
    const seg = document.createElement('div'); seg.className = 'sg-seg';
    opts.forEach(o => {
      const b = document.createElement('button');
      b.className = String(val) === String(o[0]) ? 'on' : '';
      b.textContent = o[1];
      b.onclick = () => onPick(o[0]);
      seg.appendChild(b);
    });
    card.appendChild(seg);
    return card;
  }

  function makeSliderCard(title, val, min, max, step, unit, onChange) {
    const card = document.createElement('div'); card.className = 'sg-slider-card';
    const fmt = v => (Number(v) > 0 && min < 0 ? '+' : '') + v + unit;
    card.innerHTML = '<div class="sg-slider-head"><span>' + title + '</span><span><bdi>' + fmt(val) + '</bdi></span></div>';
    const inp = document.createElement('input');
    inp.type = 'range'; inp.className = 'sg-range';
    inp.min = min; inp.max = max; inp.step = step; inp.value = val;
    inp.oninput = () => { card.querySelector('.sg-slider-head span:last-child').innerHTML = '<bdi>' + fmt(inp.value) + '</bdi>'; };
    inp.onchange = () => onChange(Number(inp.value));
    card.appendChild(inp);
    return card;
  }

  function subHeader(title) {
    const h = document.createElement('div'); h.className = 'sg-sub-head';
    const backBtn = document.createElement('button'); backBtn.className = 'sg-back-btn';
    backBtn.setAttribute('aria-label', t('رجوع', 'Back'));
    backBtn.innerHTML = backIcon();
    backBtn.onclick = () => { sub = null; renderMain(); };
    const h2 = document.createElement('h2'); h2.textContent = title;
    h.appendChild(backBtn); h.appendChild(h2);
    return h;
  }

  function needData(domain, container, renderer) {
    if (cache[domain]) {
      renderer(container, cache[domain]);
      api(domain, null, r => { if (r && r.ok) cache[domain] = r; });
      return;
    }
    container.innerHTML = '<div class="sg-skel-card"></div><div class="sg-skel-card" style="height:124px"></div>';
    api(domain, null, function (r) {
      if (!r || r.offline) {
        container.innerHTML = '<div class="sg-hero"><h2>' + t('التلفزيون غير متصل', 'TV not connected') + '</h2><p>' + t('تأكد أن التلفزيون يعمل على نفس الشبكة أو أعد الاتصال.', 'Make sure your TV is on the same network or reconnect.') + '</p><div class="sg-hero-btns"><button class="sg-btn-primary" onclick="closeSidraShell();go(3)">' + t('اتصال بتلفزيون', 'Connect TV') + '</button><button class="sg-btn-secondary" onclick="openSidraShell(\'' + tab + '\')">' + t('إعادة المحاولة', 'Retry') + '</button></div></div>';
        return;
      }
      if (r.auth) {
        container.innerHTML = '<div class="sg-hero"><h2>' + t('يلزم الاقتران', 'Pairing required') + '</h2><p>' + t('أدخل رمز الاقتران الظاهر على التلفزيون للمتابعة.', 'Enter the pairing PIN shown on your TV.') + '</p><div class="sg-hero-cta"><button class="sg-btn-primary" onclick="closeSidraShell();go(4)">' + t('إدخال الرمز', 'Enter PIN') + '</button></div></div>';
        return;
      }
      container.innerHTML = '';
      renderer(container, r);
    });
  }

  /* ---------------- TAB 1: HOME (MATCHES APPROVED REFERENCE IMAGE 2) ---------------- */
  function renderHomeTab(el) {
    const connected = Boolean(ip && !demo);
    const hero = document.createElement('div'); hero.className = 'sg-hero';
    hero.innerHTML =
      '<div class="sg-hero-row">' +
      '<div class="sg-tv-badge">' + ic('television') + '</div>' +
      '<div style="flex:1;min-width:0">' +
      '<h2>' + t('تلفزيون سِدرة', 'Sidra TV') + '</h2>' +
      '<p>' + (connected ? t('جهازك متصل وجاهز للتحكم', 'Your TV is connected and ready') : t('وضع المعاينة المحلية', 'Local preview mode')) + '</p>' +
      '</div></div>';

    const cta = document.createElement('div'); cta.className = 'sg-hero-cta';
    const b1 = document.createElement('button'); b1.className = 'sg-btn-primary';
    b1.innerHTML = ic('sliders-horizontal') + '<span>' + t('تخصيص الشاشة', 'Customize Screen') + '</span>';
    b1.onclick = () => { closeSidraShell(); design.open(); };
    const b2 = document.createElement('button'); b2.className = 'sg-btn-secondary';
    b2.innerHTML = '<span>' + t('إدارة الأجهزة والاقتران', 'Manage Devices & Pairing') + '</span>';
    b2.onclick = () => { closeSidraShell(); go(0); };
    cta.appendChild(b1); cta.appendChild(b2); hero.appendChild(cta);
    el.appendChild(hero);

    const grid = document.createElement('div'); grid.className = 'sg-grid2';
    [
      ['home_cfg', 'squares-four', t('الرئيسية والكروت', 'Home & Cards'), t('تخصيص شاشتك', 'Customize layout')],
      ['scenes_cfg', 'image', t('الخلفيات والمشاهد', 'Scenes & Photos'), t('المشاهد والأجواء', 'Scenes & moods')],
      ['saver_cfg', 'waveform', t('التوقف والأصوات', 'Saver & Sounds'), t('الأجواء الهادئة', 'Calm ambience')],
      ['prayer_cfg', 'moon-stars', t('الصلاة والأذكار', 'Prayer & Adhkar'), t('المواقيت والتنبيهات', 'Times & alerts')]
    ].forEach(c => {
      const card = document.createElement('div'); card.className = 'sg-card';
      card.innerHTML = '<div class="sg-icon-badge">' + ic(c[1]) + '</div><div><b>' + c[2] + '</b><span>' + c[3] + '</span></div>';
      card.onclick = () => { sub = c[0]; renderMain(); };
      grid.appendChild(card);
    });
    el.appendChild(grid);
  }

  /* ---------------- HOME SUBPAGES ---------------- */
  function renderHomeCfg(el) {
    el.appendChild(subHeader(t('الرئيسية والكروت', 'Home & Cards')));
    const wrap = document.createElement('div'); el.appendChild(wrap);
    needData('home', wrap, (box, d) => {
      const studioBtn = document.createElement('button');
      studioBtn.className = 'sg-btn-primary'; studioBtn.style.marginBottom = '16px';
      studioBtn.innerHTML = ic('sliders-horizontal') + '<span>' + t('فتح المحرر المرئي للكروت والترتيب', 'Open Visual Card Studio') + '</span>';
      studioBtn.onclick = () => { closeSidraShell(); design.open(); };
      box.appendChild(studioBtn);

      const g1 = document.createElement('div'); g1.className = 'sg-chip-box';
      const inAr = document.createElement('input'); inAr.className = 'sg-input'; inAr.placeholder = t('اسمك في التحية (عربي)', 'Greeting name (Arabic)'); inAr.value = d.name_ar || '';
      inAr.onchange = () => save('home', { name_ar: inAr.value });
      const inEn = document.createElement('input'); inEn.className = 'sg-input'; inEn.style.marginBottom = '0'; inEn.placeholder = t('اسمك في التحية (إنجليزي)', 'Greeting name (English)'); inEn.value = d.name_en || '';
      inEn.onchange = () => save('home', { name_en: inEn.value });
      g1.appendChild(inAr); g1.appendChild(inEn); box.appendChild(g1);

      box.appendChild(makeChipBox(t('صفاء الشاشة يبدأ بعد', 'Pure View starts after'), d.pure_after,
        [[0, t('أبدًا', 'Never')], [1, t('دقيقة', '1 min')], [2, t('دقيقتان', '2 min')], [3, t('٣ دقائق', '3 min')], [5, t('٥ دقائق', '5 min')]], v => save('home', { pure_after: v })));

      const list = document.createElement('div'); list.className = 'sg-stack';
      list.appendChild(makeToggleCard(t('إبقاء الساعة في صفاء', 'Keep clock in Pure View'), '', d.pure_keep, () => save('home', { pure_keep: !d.pure_keep })));
      list.appendChild(makeToggleCard(t('شاشة الترحيب عند التشغيل', 'Welcome screen on startup'), '', d.welcome_on, () => save('home', { welcome_on: !d.welcome_on })));
      list.appendChild(makeToggleCard(t('تفعيل الكارت الذكي', 'Use Smart Card'), t('يعرض المحتوى بالتناوب بدل ثلاث بطاقات', 'Rotates items instead of three cards'), d.smart_on, () => save('home', { smart_on: !d.smart_on })));
      box.appendChild(list);

      box.appendChild(makeChipBox(t('محتوى الكارت العريض', 'Wide card content'), d.card3,
        [['adhkar', t('أذكار', 'Adhkar')], ['weather', t('طقس', 'Weather')], ['both', t('كلاهما', 'Both')]], v => save('home', { card3: v })));
      box.appendChild(makeChipBox(t('أعمدة قائمة التطبيقات', 'All-apps grid columns'), d.columns,
        [['0', t('تلقائي', 'Auto')], ['4', '4'], ['5', '5'], ['6', '6'], ['7', '7'], ['8', '8']], v => save('home', { columns: v })));
    });
  }

  function renderScenesCfg(el) {
    el.appendChild(subHeader(t('الخلفيات والمشاهد', 'Scenes & Photos')));
    const wrap = document.createElement('div'); el.appendChild(wrap);
    needData('scenes', wrap, (box, d) => {
      const quick = document.createElement('div'); quick.className = 'sg-stack';
      quick.appendChild(makeToggleCard(t('وضع السينما', 'Cinema mode'), t('يوقف التنبيهات لمدة ٣ ساعات', 'Pauses alerts for 3 hours'), d.cinema, () => save('scenes', { cinema: !d.cinema }), 'moon-stars'));
      quick.appendChild(makeToggleCard(t('الأجواء الحية', 'Living atmosphere'), t('تتغير الخلفية والإضاءة حسب الوقت والمناسبة', 'Adapts look to time and occasions'), d.atmo, () => save('scenes', { atmo: !d.atmo }), 'sun-horizon'));
      quick.appendChild(makeToggleCard(t('لون الزجاج التفاعلي', 'Adaptive glass tint'), '', d.atmo_glass, () => save('scenes', { atmo_glass: !d.atmo_glass }), 'palette'));
      quick.appendChild(makeToggleCard(t('تخفيف إضاءة الشاشة', 'Ambient screen dimmer'), '', d.atmo_dim, () => save('scenes', { atmo_dim: !d.atmo_dim }), 'sparkle'));
      box.appendChild(quick);

      box.appendChild(makeChipBox(t('اختيار الجو', 'Choose mood'), d.atmo_now,
        [['', t('تلقائي', 'Auto')], ['dawn', t('الفجر', 'Dawn')], ['day', t('النهار', 'Day')], ['sunset', t('الغروب', 'Sunset')], ['night', t('الليل', 'Night')], ['friday', t('الجمعة', 'Friday')], ['ramadan', t('رمضان', 'Ramadan')]],
        v => save('scenes', { atmo_now: v })));

      const sec = document.createElement('div'); sec.className = 'sg-sec-title'; sec.textContent = t('مكتبة مشاهد العمق', 'Depth Scenes Library');
      box.appendChild(sec);
      const dList = document.createElement('div'); dList.className = 'sg-stack';
      (d.depth_catalog || []).forEach(sc => {
        dList.appendChild(makeActionCard(t(sc.ar, sc.en), sc.ready ? t('مثبّت على التلفزيون', 'Installed on TV') : t('متاح للتنزيل', 'Available to download'),
          sc.ready ? t('حذف', 'Remove') : t('تنزيل', 'Download'), () => {
            if (sc.ready) { if (confirm(t('حذف ملفات المشهد؟', 'Remove scene files?'))) save('scenes', { depth_delete: sc.id }); }
            else save('scenes', { depth_download: sc.id }, t('بدأ التنزيل على التلفزيون', 'Download started on TV'));
          }, 'image'));
      });
      box.appendChild(dList);
    });
  }

  function renderSaverCfg(el) {
    el.appendChild(subHeader(t('التوقف والأصوات', 'Saver & Sound Mixer')));
    const wrap = document.createElement('div'); el.appendChild(wrap);
    needData('scenes', wrap, (box, d) => {
      const act = document.createElement('div'); act.className = 'sg-stack';
      act.appendChild(makeActionCard(t('معاينة شاشة التوقف الآن', 'Preview Screen Saver'), t('تفتح مباشرة على شاشة التلفزيون', 'Opens live on TV'), t('تشغيل', 'Start'), () => save('scenes', { action: 'saver_preview' }), 'television'));
      act.appendChild(makeActionCard(t('بدء النوم الهادئ', 'Start Calm Sleep'), t('تعتيم وصوت خافت تدريجيًا', 'Gradual dim and quiet sound'), t('بدء', 'Start'), () => save('scenes', { action: 'sleep' }), 'moon-stars'));
      box.appendChild(act);

      box.appendChild(makeChipBox(t('تبدأ شاشة التوقف بعد', 'Saver starts after'), d.saver_after,
        [['0', t('أبدًا', 'Never')], ['5', t('٥ دقائق', '5m')], ['10', t('١٠ دقائق', '10m')], ['15', t('١٥ دقيقة', '15m')], ['30', t('٣٠ دقيقة', '30m')]], v => save('scenes', { saver_after: v })));

      const sec = document.createElement('div'); sec.className = 'sg-sec-title'; sec.textContent = t('خلطة الأصوات الهادئة', 'Ambient Sound Mixer');
      box.appendChild(sec);
      const mx = d.mix || {};
      [['rain', t('صوت المطر', 'Rain')], ['sea', t('أمواج البحر', 'Ocean waves')], ['birds', t('زقزقة الطيور', 'Birds')], ['fire', t('المدفأة', 'Fireplace')], ['wind', t('نسيم هادئ', 'Gentle wind')], ['night', t('سكون الليل', 'Night breeze')]].forEach(tr => {
        box.appendChild(makeSliderCard(tr[1], Number(mx[tr[0]] || 0), 0, 100, 10, '%', v => {
          const next = Object.assign({}, mx);
          if (v > 0) next[tr[0]] = v; else delete next[tr[0]];
          save('scenes', { mix: next });
        }));
      });
    });
  }

  function renderPrayerCfg(el) {
    el.appendChild(subHeader(t('الصلاة والأذكار', 'Prayer & Adhkar')));
    const wrap = document.createElement('div'); el.appendChild(wrap);
    needData('prayer', wrap, (box, d) => {
      const hero = document.createElement('div'); hero.className = 'sg-hero';
      hero.innerHTML = '<div class="sg-hero-row"><div class="sg-tv-badge">' + ic('mosque') + '</div><div style="flex:1;min-width:0"><h2>' + (d.place || t('المدينة', 'City')) + '</h2><p>' + t('إعدادات المواقيت والأذان والإقامة والأذكار الدورية', 'Prayer times, adhan voice, iqama & adhkar') + '</p></div></div>';
      box.appendChild(hero);

      const tgl = document.createElement('div'); tgl.className = 'sg-stack';
      tgl.appendChild(makeToggleCard(t('تفعيل تنبيه الصلاة', 'Prayer alerts'), '', d.alert_on, () => save('prayer', { alert_on: !d.alert_on }), 'mosque'));
      tgl.appendChild(makeToggleCard(t('تذكير الإقامة', 'Iqama reminder'), '', d.alert_iqama, () => save('prayer', { alert_iqama: !d.alert_iqama }), 'waveform'));
      tgl.appendChild(makeToggleCard(t('الأذكار الدورية', 'Periodic adhkar'), '', d.dhikr_on, () => save('prayer', { dhikr_on: !d.dhikr_on }), 'sparkle'));
      tgl.appendChild(makeToggleCard(t('تنبيه السحور في رمضان', 'Ramadan Suhoor alert'), '', d.suhoor_alert, () => save('prayer', { suhoor_alert: !d.suhoor_alert }), 'moon-stars'));
      box.appendChild(tgl);

      box.appendChild(makeChipBox(t('صوت المؤذن', 'Muezzin voice'), d.adhan_voice,
        [['0', t('المدينة', 'Madinah')], ['1', t('مكة', 'Makkah')], ['2', t('مصر', 'Egypt')], ['3', t('الأقصى', 'Al-Aqsa')], ['4', t('عُمان', 'Oman')]], v => save('prayer', { adhan_voice: v })));
      box.appendChild(makeChipBox(t('طريقة الحساب', 'Calculation method'), d.method,
        [['auto', t('تلقائي', 'Auto')], ['0', t('أم القرى', 'Umm al-Qura')], ['1', t('مصر', 'Egypt')], ['2', t('الرابطة', 'MWL')], ['3', t('كراتشي', 'Karachi')], ['4', t('أمريكا الشمالية', 'ISNA')]], v => save('prayer', { method: v })));

      const sec = document.createElement('div'); sec.className = 'sg-sec-title'; sec.textContent = t('تعديل فروق المواقيت', 'Prayer Time Offsets');
      box.appendChild(sec);
      [['adj_0', t('الفجر', 'Fajr')], ['adj_2', t('الظهر', 'Dhuhr')], ['adj_3', t('العصر', 'Asr')], ['adj_4', t('المغرب', 'Maghrib')], ['adj_5', t('العشاء', 'Isha')]].forEach(pr => {
        box.appendChild(makeSliderCard(pr[1], Number(d[pr[0]] || 0), -30, 30, 1, t(' د', 'm'), v => { const p = {}; p[pr[0]] = v; save('prayer', p); }));
      });
    });
  }

  /* ---------------- MODAL GLASS SHEETS (MESSAGES + CUSTOM REMOTE MANAGER) ---------------- */
  function getModal() {
    const parent = qs('#sgShell') || document.body;
    let m = qs('#sgModal');
    if (!m) {
      m = document.createElement('div'); m.id = 'sgModal';
      m.onclick = e => { if (e.target === m) m.className = ''; };
      parent.appendChild(m);
    }
    return m;
  }

  function openMessageModal() {
    const m = getModal();
    const savedWho = (window.localStorage ? localStorage.getItem('sidra_who') || '' : '');
    m.innerHTML = '<div class="sg-modal-box"><div class="sg-modal-head"><b>' + t('رسالة تظهر على التلفزيون', 'Send Message to TV') + '</b><button class="sg-back-btn" id="sgMClose" aria-label="Close">' + ic('x') + '</button></div>' +
      '<input class="sg-input" id="sgMWho" placeholder="' + t('اسمك', 'Your name') + '" value="' + savedWho + '">' +
      '<input class="sg-input" id="sgMTxt" maxlength="200" placeholder="' + t('اكتب رسالتك لأهل البيت', 'Write a message for the TV') + '">' +
      '<button class="sg-btn-primary" id="sgMSend">' + ic('chat-circle-text') + '<span>' + t('إرسال الآن', 'Send Now') + '</span></button></div>';
    m.className = 'on';
    qs('#sgMClose').onclick = () => { m.className = ''; };
    qs('#sgMSend').onclick = () => {
      const who = qs('#sgMWho').value.trim(), txt = qs('#sgMTxt').value.trim();
      if (!who || !txt) { toast(t('اكتب اسمك والرسالة', 'Enter name & message')); return; }
      try { if (window.localStorage) localStorage.setItem('sidra_who', who); } catch (e) {}
      rmAsk('message', JSON.stringify({ n: who, d: 0, m: txt }), r => {
        toast(r && r.r === 'ok' ? t('وصلت الرسالة للتلفزيون', 'Sent to TV') : t('تعذّر الإرسال', 'Send failed'));
        if (r && r.r === 'ok') m.className = '';
      });
    };
  }

  function openCustomManager() {
    const m = getModal();
    const btns = loadCustomBtns();
    m.innerHTML = '<div class="sg-modal-box"><div class="sg-modal-head"><b>' + t('تخصيص أزرار الريموت', 'Customize Remote Buttons') + '</b><button class="sg-back-btn" id="sgCClose" aria-label="Close">' + ic('x') + '</button></div>' +
      '<div id="sgCList" class="sg-stack"></div>' +
      '<div class="sg-sec-title">' + t('إضافة تطبيق مثبت على التلفزيون', 'Add Installed TV App') + '</div>' +
      '<div id="sgCApps" class="sg-stack"><div class="sg-skel-card" style="height:56px"></div></div>' +
      '<button class="sg-btn-secondary" style="margin-top:8px" id="sgCReset">' + t('استعادة الأزرار الافتراضية', 'Reset Default Buttons') + '</button></div>';
    m.className = 'on';
    qs('#sgCClose').onclick = () => { m.className = ''; renderMain(); };
    qs('#sgCReset').onclick = () => { saveCustomBtns(DEFAULT_CUSTOM.slice()); toast(t('تمت الاستعادة', 'Reset done')); openCustomManager(); };

    const cList = qs('#sgCList');
    btns.forEach((b, idx) => {
      const row = document.createElement('div'); row.className = 'sg-item-card';
      row.innerHTML = '<div class="sg-row-main"><b>' + t(b.labelAr, b.labelEn) + '</b><small><bdi>' + (b.kind === 'app' ? b.target : t('إجراء سِدرة', 'Sidra action')) + '</bdi></small></div>';
      const ctrls = document.createElement('div');
      ctrls.style.cssText = 'display:flex;align-items:center;flex-shrink:0';

      if (idx > 0) {
        const up = document.createElement('button'); up.className = 'sg-back-btn'; up.style.cssText = 'width:34px;height:34px;min-height:34px;margin-inline-start:6px';
        up.innerHTML = ic('arrow-up'); up.setAttribute('aria-label', 'Move up');
        up.onclick = () => { const tmp = btns[idx - 1]; btns[idx - 1] = btns[idx]; btns[idx] = tmp; saveCustomBtns(btns); openCustomManager(); };
        ctrls.appendChild(up);
      }
      if (idx < btns.length - 1) {
        const dn = document.createElement('button'); dn.className = 'sg-back-btn'; dn.style.cssText = 'width:34px;height:34px;min-height:34px;margin-inline-start:6px';
        dn.innerHTML = ic('arrow-down'); dn.setAttribute('aria-label', 'Move down');
        dn.onclick = () => { const tmp = btns[idx + 1]; btns[idx + 1] = btns[idx]; btns[idx] = tmp; saveCustomBtns(btns); openCustomManager(); };
        ctrls.appendChild(dn);
      }
      const del = document.createElement('button'); del.className = 'sg-back-btn'; del.style.cssText = 'width:34px;height:34px;min-height:34px;margin-inline-start:6px';
      del.innerHTML = ic('x'); del.setAttribute('aria-label', 'Remove');
      del.onclick = () => { btns.splice(idx, 1); saveCustomBtns(btns); openCustomManager(); };
      ctrls.appendChild(del);

      row.appendChild(ctrls); cList.appendChild(row);
    });

    rmAsk('apps', '', r => {
      const box = qs('#sgCApps'); if (!box) return;
      box.innerHTML = '';
      if (!r || r.offline || !Array.isArray(r.items)) {
        box.innerHTML = '<div class="sg-chip-box" style="font-size:13px;color:var(--ink-2)">' + t('اتصل بالتلفزيون لاكتشاف التطبيقات المثبتة', 'Connect to TV to discover installed apps') + '</div>';
        return;
      }
      r.items.slice(0, 12).forEach(app => {
        const candidate = { id: 'app_' + app.p, labelAr: app.n, labelEn: app.n, kind: 'app', target: app.p, icon: 'squares-four' };
        const row = makeActionCard(app.n, t('تجربة وإضافة للريموت', 'Test & add to remote'), t('تجربة +', 'Test +'), () => {
          runCustomAction(candidate, ok => {
            if (ok && !btns.some(x => x.target === app.p)) {
              btns.push(candidate); saveCustomBtns(btns); toast(t('تم التحقق وإضافة ', 'Verified & added ') + app.n); openCustomManager();
            }
          });
        }, 'squares-four');
        box.appendChild(row);
      });
    });
  }

  /* ---------------- TAB 2: PROFESSIONAL REMOTE ---------------- */
  function renderRemoteTab(el) {
    const kBtn = (op, arg, iconName, aria, cls) =>
      '<button class="' + (cls || '') + '" aria-label="' + aria + '" data-op="' + op + '" data-arg="' + arg + '">' + (iconName === 'OK' ? 'OK' : ic(iconName)) + '</button>';

    const wrap = document.createElement('div');
    wrap.className = 'sg-remote-wrap';
    wrap.innerHTML =
      '<div class="sg-pad"><i></i>' + kBtn('key', 'up', 'caret-up', t('أعلى', 'Up')) + '<i></i>' +
      kBtn('key', 'left', 'caret-left', t('يسار', 'Left')) +
      kBtn('key', 'ok', 'OK', t('اختيار', 'OK'), 'ok') +
      kBtn('key', 'right', 'caret-right', t('يمين', 'Right')) +
      '<i></i>' + kBtn('key', 'down', 'caret-down', t('أسفل', 'Down')) + '<i></i></div>' +
      '<div class="sg-rm-row">' +
      kBtn('key', 'back', 'arrow-u-up-left', t('رجوع', 'Back'), 'sg-rm-btn') +
      kBtn('key', 'home', 'house', t('الرئيسية', 'Home'), 'sg-rm-btn') +
      kBtn('key', 'menu', 'list', t('القائمة', 'Menu'), 'sg-rm-btn') +
      '</div>' +
      '<div class="sg-rm-row">' +
      kBtn('vol', 'down', 'speaker-low', t('خفض الصوت', 'Volume Down'), 'sg-rm-btn') +
      kBtn('vol', 'mute', 'speaker-slash', t('كتم', 'Mute'), 'sg-rm-btn') +
      kBtn('vol', 'up', 'speaker-high', t('رفع الصوت', 'Volume Up'), 'sg-rm-btn') +
      '</div>' +
      '<div id="sound" hidden><i><b></b></i><span></span></div>' +
      '<div class="sg-rm-row4">' +
      '<button class="sg-rm-btn" id="rmPrev" aria-label="Prev">' + ic('skip-back-fill') + '</button>' +
      '<button class="sg-rm-btn" id="rmPlay" aria-label="Play/Pause">' + ic('play-fill') + '</button>' +
      '<button class="sg-rm-btn" id="rmStop" aria-label="Stop">' + ic('stop-fill') + '</button>' +
      '<button class="sg-rm-btn" id="rmNext" aria-label="Next">' + ic('skip-forward-fill') + '</button>' +
      '</div>' +
      '<div class="sg-rm-row">' +
      '<button class="sg-rm-btn" id="rqApps">' + ic('squares-four') + '<span>' + t('التطبيقات', 'Apps') + '</span></button>' +
      '<button class="sg-rm-btn" id="rqRadio">' + ic('broadcast') + '<span>' + t('الإذاعة', 'Radio') + '</span></button>' +
      '<button class="sg-rm-btn" id="rqMsg">' + ic('chat-circle-text') + '<span>' + t('رسالة', 'Message') + '</span></button>' +
      '</div>';
    el.appendChild(wrap);

    for (const b of wrap.querySelectorAll('button[data-op]')) {
      const op = b.dataset.op, arg = b.dataset.arg;
      b.onclick = () => { if (navigator.vibrate) navigator.vibrate(10); send(op, arg); };
    }
    qs('#rmPrev').onclick = () => save('quran', { action: 'ibtihal_prev' }, t('السابق', 'Previous'));
    qs('#rmPlay').onclick = () => save('quran', { action: 'toggle_play' }, t('تشغيل / إيقاف مؤقت', 'Play / Pause'));
    qs('#rmStop').onclick = () => save('quran', { action: 'stop_all' }, t('تم الإيقاف', 'Stopped'));
    qs('#rmNext').onclick = () => save('quran', { action: 'ibtihal_next' }, t('التالي', 'Next'));
    qs('#rqApps').onclick = () => rmOpen('apps');
    qs('#rqRadio').onclick = () => rmOpen('stations');
    qs('#rqMsg').onclick = openMessageModal;
    if (!demo && ip) send('sound', '');

    // Custom Remote Shortcuts
    const shHead = document.createElement('div');
    shHead.style.cssText = 'display:flex;align-items:center;justify-content:space-between;margin:20px 4px 10px';
    shHead.innerHTML = '<span style="font-size:13.5px;font-weight:700;color:var(--ink-2)">' + t('اختصارات مخصصة', 'Custom Shortcuts') + '</span>';
    const editBtn = document.createElement('button');
    editBtn.className = 'sg-btn-secondary';
    editBtn.style.cssText = 'min-height:34px;padding:0 14px;font-size:12.5px;width:auto';
    editBtn.innerHTML = ic('plus') + '<span>' + t('تخصيص', 'Edit') + '</span>';
    editBtn.onclick = openCustomManager;
    shHead.appendChild(editBtn);
    el.appendChild(shHead);

    const cGrid = document.createElement('div'); cGrid.className = 'sg-custom-grid';
    loadCustomBtns().forEach(cb => {
      const btn = document.createElement('button'); btn.className = 'sg-custom-btn';
      btn.innerHTML = '<span class="sg-custom-lbl">' + ic(cb.icon || 'sparkle') + '<span style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap">' + t(cb.labelAr, cb.labelEn) + '</span></span><span class="sg-chev">' + chevIcon() + '</span>';
      btn.onclick = () => runCustomAction(cb);
      cGrid.appendChild(btn);
    });
    el.appendChild(cGrid);
  }

  /* ---------------- TAB 3: LIBRARY (3x2 MUSHAF GRID + SEGMENTED + AUDIO PLAYER) ---------------- */
  function renderLibraryTab(el) {
    const wrap = document.createElement('div'); el.appendChild(wrap);
    needData('quran', wrap, (box, d) => {
      const sIdx = Math.max(1, Math.min(114, Number(d.mushaf_surah || 1)));
      const sName = ar ? ('سورة ' + SURAHS_AR[sIdx]) : ('Surah ' + SURAHS_EN[sIdx]);
      const hero = document.createElement('div'); hero.className = 'sg-hero';
      hero.innerHTML = '<div class="sg-hero-row"><div class="sg-tv-badge">' + ic('book-open-text') + '</div><div style="flex:1;min-width:0"><h2>' + t('المصحف الشريف', 'The Noble Mushaf') + '</h2><p>' + sName + ' · ' + t('صفحة ', 'Page ') + '<bdi>' + d.mushaf_page + '</bdi></p></div></div>';
      const hb = document.createElement('div'); hb.className = 'sg-hero-btns';
      const rBtn = document.createElement('button'); rBtn.className = 'sg-btn-primary'; rBtn.textContent = t('متابعة القراءة', 'Resume Reading');
      rBtn.onclick = () => save('quran', { action: 'open_mushaf', surah: sIdx, from: d.mushaf_ayah }, t('فُتح المصحف على التلفزيون', 'Mushaf opened on TV'));
      const sBtn = document.createElement('button'); sBtn.className = 'sg-btn-secondary'; sBtn.textContent = t('إذاعات القرآن', 'Quran Radio');
      sBtn.onclick = () => rmOpen('stations');
      hb.appendChild(rBtn); hb.appendChild(sBtn); hero.appendChild(hb);
      box.appendChild(hero);

      // Connected Glass Segmented Control — Mushaf Edition
      box.appendChild(makeSegmentedTrack(t('نوع المصحف', 'Mushaf Edition'), d.mushaf_style,
        [['plain', t('العادي', 'Standard')], ['print', t('الاحترافي', 'Professional') + (d.print_ready ? ' ✓' : '')]], v => save('quran', { mushaf_style: v })));

      // 3x2 Responsive Mushaf Theme Grid (Matches Approved Reference Image 1)
      const thTitle = document.createElement('div'); thTitle.className = 'sg-sec-title'; thTitle.textContent = t('ألوان المصحف', 'Mushaf Theme');
      box.appendChild(thTitle);
      const mGrid = document.createElement('div'); mGrid.className = 'sg-mushaf-grid';
      [[-1, t('تلقائي', 'Auto'), '#9AA0A6'], [0, t('كلاسيك', 'Classic'), '#D7C4A3'], [1, t('ليلي', 'Midnight'), '#2B3A4E'], [2, t('زمردي', 'Emerald'), '#3A8268'], [3, t('ياقوتي', 'Sapphire'), '#264F82'], [5, t('مخطوطة', 'Vintage'), '#C8A978']].forEach(th => {
        const b = document.createElement('button');
        b.className = 'sg-mushaf-card' + (String(d.mushaf_theme3) === String(th[0]) ? ' on' : '');
        b.innerHTML = '<span class="sg-mushaf-dot" style="background:' + th[2] + '"></span><span>' + th[1] + '</span>';
        b.onclick = () => save('quran', { mushaf_theme3: th[0] });
        mGrid.appendChild(b);
      });
      box.appendChild(mGrid);

      // Connected Glass Segmented Control — Tafsir Source
      box.appendChild(makeSegmentedTrack(t('مصدر التفسير', 'Tafsir Source'), d.mushaf_tafsir,
        [['0', t('التفسير الميسّر', 'Al-Muyassar')], ['1', t('المختصر في التفسير', 'Al-Mukhtasar')]], v => save('quran', { mushaf_tafsir: v })));

      // Upgraded Audio Player Card
      const secP = document.createElement('div'); secP.className = 'sg-sec-title'; secP.textContent = t('المشغّل الصوتي', 'Audio Player');
      box.appendChild(secP);
      const nowTxt = d.quran_active ? d.quran_label : (d.ibtihal_active ? d.ibtihal_title : t('لا يوجد تشغيل حالي', 'Nothing playing'));
      const pCard = document.createElement('div'); pCard.className = 'sg-player-card';
      pCard.innerHTML =
        '<div class="sg-player-top"><span class="sg-row-icon">' + ic('waveform') + '</span><div class="sg-row-main"><b>' + nowTxt + '</b><small>' + t('التحكم في التلاوة والإذاعة', 'Recitation & radio controls') + '</small></div></div>' +
        '<div class="sg-player-ctrls">' +
        '<button class="sg-rm-btn" id="lpPrev" aria-label="Prev">' + ic('skip-back-fill') + '</button>' +
        '<button class="sg-rm-btn" id="lpPlay" aria-label="Play">' + ic((d.quran_active || d.ibtihal_active) ? 'pause-fill' : 'play-fill') + '</button>' +
        '<button class="sg-rm-btn" id="lpStop" aria-label="Stop">' + ic('stop-fill') + '</button>' +
        '<button class="sg-rm-btn" id="lpNext" aria-label="Next">' + ic('skip-forward-fill') + '</button>' +
        '</div>';
      box.appendChild(pCard);
      pCard.querySelector('#lpPrev').onclick = () => save('quran', { action: 'ibtihal_prev' }, t('السابق', 'Previous'));
      pCard.querySelector('#lpPlay').onclick = () => save('quran', { action: 'toggle_play' }, t('تشغيل / إيقاف مؤقت', 'Play / Pause'));
      pCard.querySelector('#lpStop').onclick = () => save('quran', { action: 'stop_all' }, t('تم الإيقاف', 'Stopped'));
      pCard.querySelector('#lpNext').onclick = () => save('quran', { action: 'ibtihal_next' }, t('التالي', 'Next'));

      const shStack = document.createElement('div'); shStack.className = 'sg-stack';
      shStack.appendChild(makeToggleCard(t('تشغيل عشوائي', 'Shuffle playback'), '', d.ibtihal_shuffle, () => save('quran', { action: 'ibtihal_shuffle' }), 'sparkle'));
      box.appendChild(shStack);

      if (d.khatma_juzs && d.khatma_juzs.length) {
        box.appendChild(makeChipBox(t('ختمة البيت', 'Household Khatma'), '', d.khatma_juzs.map(j => [j.j, t('جزء ', 'Juz ') + j.j]), jVal => {
          const cur = d.khatma_juzs.find(x => String(x.j) === String(jVal));
          save('quran', { action: 'khatma_mark', juz: Number(jVal), read: !(cur && cur.done) });
        }));
      }
    });
  }

  /* ---------------- TAB 4: SPACED FLOATING CARD SETTINGS (MATCHES REFERENCE IMAGE 1) ---------------- */
  function renderSettingsTab(el) {
    const s1 = document.createElement('div'); s1.className = 'sg-sec-title'; s1.textContent = t('تطبيق الموبايل', 'Mobile App');
    el.appendChild(s1);
    const mob = document.createElement('div'); mob.className = 'sg-stack';
    mob.appendChild(makeActionCard(t('لون التمييز والمظهر', 'Accent Color'), t('تلوين زجاجي خفيف مع ثبات خلفية سِدرة', 'Subtle glass tint on Sidra background'), '', () => { sub = 'set_accent'; renderMain(); }, 'palette'));
    mob.appendChild(makeActionCard(t('اللغة والاتجاه', 'Language & Direction'), ar ? 'العربية' : 'English', '', () => { sub = 'set_lang'; renderMain(); }, 'globe'));
    el.appendChild(mob);

    const s2 = document.createElement('div'); s2.className = 'sg-sec-title'; s2.textContent = t('إدارة التلفزيون', 'TV Management');
    el.appendChild(s2);
    const tvList = document.createElement('div'); tvList.className = 'sg-stack';
    tvList.appendChild(makeActionCard(t('إضافات سِدرة', 'Sidra Add-ons'), t('القرآن والذكر، العائلة، والمظهر والأدوات', 'Quran & Dhikr, Family, Look & Tools'), '', () => { sub = 'set_addons'; renderMain(); }, 'sparkle'));
    tvList.appendChild(makeActionCard(t('لغة التلفزيون', 'TV Language & Accessibility'), t('اللغة وإمكانية الوصول وتقليل الحركة', 'Language, 24h clock & motion'), '', () => { sub = 'set_a11y'; renderMain(); }, 'globe'));
    tvList.appendChild(makeActionCard(t('المساحة والتنظيف والجهاز', 'Device, Storage & Backup'), t('إدارة ملفات الجهاز، النسخ الاحتياطي و', 'Storage bar, backup & ') + '<bdi>HDMI</bdi>', '', () => { sub = 'set_device'; renderMain(); }, 'hard-drives'));
    el.appendChild(tvList);
  }

  function renderSetAccent(el) {
    el.appendChild(subHeader(t('لون التمييز', 'Accent Color')));
    const swBar = document.createElement('div'); swBar.className = 'sg-swatch-bar';
    ACCENTS.forEach(a => {
      const b = document.createElement('button');
      b.className = 'sg-swatch' + (curAccent === a.hex ? ' on' : '');
      b.style.background = a.hex;
      b.setAttribute('aria-label', t(a.ar, a.en));
      b.onclick = () => { applyAccent(a.hex, true); toast(t('تم تطبيق اللون ', 'Applied ') + t(a.ar, a.en)); renderMain(); };
      swBar.appendChild(b);
    });
    const custom = document.createElement('label'); custom.className = 'sg-color-custom';
    custom.innerHTML = '<input type="color" value="' + curAccent + '"><span>' + t('مخصص', 'Custom') + '</span>';
    custom.querySelector('input').onchange = e => { applyAccent(e.target.value, true); renderMain(); };
    swBar.appendChild(custom);
    el.appendChild(swBar);

    if (curAccent !== DEFAULT_ACCENT) {
      const st = document.createElement('div'); st.className = 'sg-stack';
      st.appendChild(makeActionCard(t('استعادة اللون الافتراضي', 'Reset to Default Accent'), t('الفضي الزجاجي المحايد', 'Neutral Glass Silver'), t('استعادة', 'Reset'), () => {
        applyAccent(DEFAULT_ACCENT, true); toast(t('تمت استعادة الفضي الزجاجي', 'Restored Glass Silver')); renderMain();
      }, 'palette'));
      el.appendChild(st);
    }
  }

  function renderSetLang(el) {
    el.appendChild(subHeader(t('لغة تطبيق الموبايل', 'Mobile App Language')));
    el.appendChild(makeSegmentedTrack(t('لغة الواجهة', 'Interface Language'), ar ? 'ar' : 'en', [['ar', 'العربية'], ['en', 'English']], v => {
      ar = (v === 'ar');
      document.documentElement.lang = ar ? 'ar' : 'en';
      document.documentElement.dir = ar ? 'rtl' : 'ltr';
      updateChromeLabels(); renderMain();
    }));
  }

  function renderSetAddons(el) {
    el.appendChild(subHeader(t('إضافات سِدرة', 'Sidra Add-ons')));
    const wrap = document.createElement('div'); el.appendChild(wrap);
    needData('device', wrap, (box, d) => {
      const byId = {}; (d.addons || []).forEach(ad => { byId[ad.id] = ad; });
      const groups = [
        [t('القرآن والذكر', 'Quran & Dhikr'), [
          ['quran', 'book-open-text', t('قراء وتلاوات أونلاين وعلى الجهاز', 'Reciters & surahs online or offline')],
          ['ibtihal', 'waveform', t('مكتبة الابتهالات والمشغّل', 'Sheikhs audio library & player')],
          ['adhkar', 'mosque', t('أذكار الصباح والمساء وحديث اليوم', 'Morning/evening adhkar & hadith')],
          ['husn', 'speaker-high', t('أذكار صوتية من حصن المسلم', 'Spoken adhkar from Hisn al-Muslim')],
          ['adhan', 'broadcast', t('اختيار أصوات المؤذنين', 'Choose muezzin voices')],
          ['ramadan', 'moon-stars', t('إمساكية الشهر والعد التنازلي', 'Ramadan timetable & countdown')]
        ]],
        [t('العائلة والمنزل', 'Family & Home'), [
          ['khatma', 'users-three', t('توزيع أجزاء الختمة على أهل البيت', 'Share 30 juz with family')],
          ['majlis', 'users-three', t('جلسة قراءة وذكر وقصص ومسابقات', 'Family reading, stories & quiz')],
          ['kids', 'sparkle', t('تحفيظ جزء عمّ بالتكرار للأطفال', 'Kids Juz Amma memorising')],
          ['messages', 'chat-circle-text', t('عرض رسائل الموبايل على التلفزيون', 'Show phone messages on TV')]
        ]],
        [t('المظهر والأدوات', 'Look & Tools'), [
          ['live', 'image', t('خلفيات ومشاهد متحركة للرئيسية', 'Animated scenes behind home')],
          ['storage', 'hard-drives', t('مراقبة المساحة وتنظيف الملفات', 'Check storage & clean files')],
          ['phone', 'game-controller', t('إرسال الروابط والتحكم من الهاتف', 'Send links & remote from phone')]
        ]]
      ];
      groups.forEach(g => {
        const gt = document.createElement('div'); gt.className = 'sg-sec-title'; gt.textContent = g[0]; box.appendChild(gt);
        const gl = document.createElement('div'); gl.className = 'sg-stack';
        g[1].forEach(item => {
          const ad = byId[item[0]]; if (!ad) return;
          gl.appendChild(makeToggleCard(t(ad.ar, ad.en), item[2], ad.on, () => save('device', { addon_toggle: ad.id }), item[1]));
        });
        box.appendChild(gl);
      });
    });
  }

  function renderSetA11y(el) {
    el.appendChild(subHeader(t('لغة التلفزيون وإمكانية الوصول', 'TV Language & Accessibility')));
    const wrap = document.createElement('div'); el.appendChild(wrap);
    needData('device', wrap, (box, d) => {
      box.appendChild(makeSegmentedTrack(t('لغة التلفزيون', 'TV Language'), d.lang, [['ar', 'العربية'], ['en', 'English']], v => save('device', { lang: v })));
      const a11y = document.createElement('div'); a11y.className = 'sg-stack';
      a11y.appendChild(makeToggleCard(t('نظام ٢٤ ساعة', '24-hour clock'), '', d.clock24, () => save('device', { clock24: !d.clock24 })));
      a11y.appendChild(makeToggleCard(t('التنقل السلس', 'Gliding navigation'), '', d.nav_motion, () => save('device', { nav_motion: !d.nav_motion })));
      a11y.appendChild(makeToggleCard(t('تقليل الحركة', 'Reduce motion'), '', d.reduce_motion, () => save('device', { reduce_motion: !d.reduce_motion })));
      a11y.appendChild(makeToggleCard(t('تباين عالٍ', 'High contrast'), '', d.high_contrast, () => save('device', { high_contrast: !d.high_contrast })));
      box.appendChild(a11y);
    });
  }

  function renderSetDevice(el) {
    el.appendChild(subHeader(t('المساحة والتنظيف والجهاز', 'Device, Storage & Backup')));
    const wrap = document.createElement('div'); el.appendChild(wrap);
    needData('device', wrap, (box, d) => {
      const total = Math.max(1, Number(d.total_mb || 0));
      const free = Math.max(0, Number(d.free_mb || 0));
      const usedPct = Math.min(100, Math.max(4, Math.round(((total - free) / total) * 100)));

      const stCard = document.createElement('div'); stCard.className = 'sg-storage-card';
      stCard.innerHTML =
        '<div class="sg-storage-top"><span style="font-weight:700">' + t('مساحة التخزين على التلفزيون', 'TV Storage Usage') + '</span><span style="color:var(--accent);font-weight:700"><bdi>' + free + ' / ' + total + ' MB</bdi></span></div>' +
        '<div class="sg-storage-bar"><div class="sg-storage-fill" style="width:' + usedPct + '%"></div></div>' +
        '<div style="margin-top:8px;font-size:12px;color:var(--ink-2)">' + t('المساحة الحرة المتاحة للتنزيلات والمصحف والمشاهد', 'Free space available for Mushaf & scenes') + '</div>';
      box.appendChild(stCard);

      const dev = document.createElement('div'); dev.className = 'sg-stack';
      dev.appendChild(makeActionCard(t('معلومات التلفزيون', 'TV Information'), '<bdi>' + (d.model || 'Android TV') + ' · API ' + (d.sdk || '') + (ip ? ' · ' + ip : '') + '</bdi>', '', () => save('device', { action: 'open_fix' }), 'television'));
      dev.appendChild(makeActionCard(t('إدارة ملفات الجهاز والتنظيف', 'Manage Storage & Cleanup'), t('فتح شاشة التنظيف على التلفزيون', 'Open cleanup screen on TV'), '', () => save('device', { action: 'open_storage' }), 'hard-drives'));
      dev.appendChild(makeActionCard(t('حفظ نسخة احتياطية الآن', 'Save backup on TV'), d.admin_left > 0 ? t('صلاحية النسخ مفتوحة', 'Backup window open') : t('افتح صلاحية النسخ من التلفزيون', 'Allow backup on TV settings'), '', () => save('device', { action: 'backup_save' }), 'cloud-arrow-down'));
      dev.appendChild(makeActionCard(t('مصادر الإدخال', 'TV Inputs') + ' <bdi>HDMI</bdi>', t('التبديل بين مداخل التلفزيون', 'Switch between TV inputs'), '', () => save('device', { action: 'open_sources' }), 'sliders-horizontal'));
      box.appendChild(dev);
    });
  }

  const DOCK_TABS = [
    { id: 'home', reg: 'house', duo: 'house-duotone', spanId: 'ntHome' },
    { id: 'remote', reg: 'game-controller', duo: 'game-controller-duotone', spanId: 'ntRemote' },
    { id: 'library', reg: 'book-open-text', duo: 'book-open-text-duotone', spanId: 'ntLib' },
    { id: 'settings', reg: 'gear-six', duo: 'gear-six-duotone', spanId: 'ntSet' }
  ];

  function renderMain() {
    const main = qs('#sgMain'); if (!main) return;
    main.innerHTML = ''; main.scrollTop = 0;
    if (sub === 'home_cfg') renderHomeCfg(main);
    else if (sub === 'scenes_cfg') renderScenesCfg(main);
    else if (sub === 'saver_cfg') renderSaverCfg(main);
    else if (sub === 'prayer_cfg') renderPrayerCfg(main);
    else if (sub === 'set_accent') renderSetAccent(main);
    else if (sub === 'set_lang') renderSetLang(main);
    else if (sub === 'set_addons') renderSetAddons(main);
    else if (sub === 'set_a11y') renderSetA11y(main);
    else if (sub === 'set_device') renderSetDevice(main);
    else if (tab === 'home') renderHomeTab(main);
    else if (tab === 'remote') renderRemoteTab(main);
    else if (tab === 'library') renderLibraryTab(main);
    else if (tab === 'settings') renderSettingsTab(main);

    const idx = Math.max(0, DOCK_TABS.findIndex(x => x.id === tab));
    DOCK_TABS.forEach(dt => {
      const btn = qs('#sgNav button[data-tab="' + dt.id + '"]');
      if (!btn) return;
      const isOn = dt.id === tab;
      btn.className = isOn ? 'on' : '';
      const slot = btn.querySelector('.sg-dock-ic');
      if (slot) slot.innerHTML = ic(isOn ? dt.duo : dt.reg);
    });
    const lens = qs('#sgDockLens');
    if (lens) {
      const visualIdx = ar ? (3 - idx) : idx;
      lens.style.transform = 'translateX(' + (visualIdx * 100) + '%)';
    }
  }

  function buildShell() {
    let shell = qs('#sgShell');
    if (!shell) {
      shell = document.createElement('div'); shell.id = 'sgShell';
      const navBtnsHtml = DOCK_TABS.map(dt =>
        '<button data-tab="' + dt.id + '"><span class="sg-dock-ic">' + ic(dt.reg) + '</span><span id="' + dt.spanId + '"></span></button>'
      ).join('');
      shell.innerHTML =
        '<div class="sg-top"><div class="sg-brand"><span class="sg-logo">' + LOGO_SVG + '</span><span id="sgBrandTxt"></span></div>' +
        '<div class="sg-top-actions"><span class="sg-conn-chip" id="sgConnChip"><i></i><span id="sgConnTxt"></span></span></div></div>' +
        '<div class="sg-main" id="sgMain"></div>' +
        '<nav class="sg-nav" id="sgNav"><div class="sg-dock-lens" id="sgDockLens"></div>' + navBtnsHtml + '</nav>';
      document.body.appendChild(shell);
      shell.querySelectorAll('#sgNav button').forEach(b => {
        b.onclick = () => { tab = b.dataset.tab; sub = null; renderMain(); };
      });
    }
    updateChromeLabels();
    return shell;
  }

  function updateChromeLabels() {
    qs('#sgBrandTxt').textContent = t('سِدرة', 'Sidra');
    const connected = Boolean(ip && !demo);
    const chip = qs('#sgConnChip');
    if (chip) chip.className = 'sg-conn-chip' + (connected ? '' : ' off');
    const ctxt = qs('#sgConnTxt');
    if (ctxt) ctxt.textContent = connected ? t('متصل', 'Connected') : t('معاينة', 'Preview');
    qs('#ntHome').textContent = t('الرئيسية', 'Home');
    qs('#ntRemote').textContent = t('الريموت', 'Remote');
    qs('#ntLib').textContent = t('المكتبة', 'Library');
    qs('#ntSet').textContent = t('الإعدادات', 'Settings');
  }

  window.openSidraShell = function (startTab) {
    tab = startTab || 'home'; sub = null; cache = {};
    const shell = buildShell();
    shell.className = 'on';
    renderMain();
  };

  window.closeSidraShell = function () {
    const shell = qs('#sgShell');
    if (shell) shell.className = '';
  };
})();
