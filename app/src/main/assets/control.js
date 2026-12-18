// Sidra Mobile Control Hub — Dedicated full-parity controller for /api/control
(function(){
  const DOMAINS = [
    {id:'home', ar:'الرئيسية والكروت', en:'Home & Cards'},
    {id:'scenes', ar:'المشاهد والتوقف', en:'Scenes & Saver'},
    {id:'quran', ar:'المصحف والقرآن', en:'Mushaf & Quran'},
    {id:'prayer', ar:'الصلاة والأذكار', en:'Prayer & Adhkar'},
    {id:'device', ar:'الإضافات والجهاز', en:'Add-ons & Device'}
  ];
  let curDomain = 'home', state = {};
  const q = function(s){ return document.querySelector(s); };

  function ask(domain, body, cb) {
    rmAsk('control:' + domain, body ? JSON.stringify(body) : '', function(r){
      if (r && r.ok) { state[domain] = r; }
      if (cb) cb(r);
    });
  }

  function rowSwitch(label, val, onToggle) {
    const b = document.createElement('button');
    b.className = 'chRow';
    b.innerHTML = '<i>' + (val ? '✓' : '○') + '</i><span style="flex:1">' + label + '</span><small style="color:var(--gold)">' + (val ? t('مفعّل','On') : t('متوقف','Off')) + '</small>';
    b.onclick = onToggle;
    return b;
  }

  function rowChoice(label, val, options, onPick) {
    const wrap = document.createElement('div');
    wrap.className = 'chGroup';
    const h = document.createElement('div');
    h.className = 'chLabel';
    h.textContent = label;
    wrap.appendChild(h);
    const chips = document.createElement('div');
    chips.className = 'rmChips';
    options.forEach(function(opt){
      const btn = document.createElement('button');
      btn.className = String(val) === String(opt[0]) ? 'on' : '';
      btn.textContent = opt[1];
      btn.onclick = function(){ onPick(opt[0]); };
      chips.appendChild(btn);
    });
    wrap.appendChild(chips);
    return wrap;
  }

  function rowAction(icon, label, sub, onClick) {
    const b = document.createElement('button');
    b.className = 'chRow';
    b.innerHTML = '<i>' + icon + '</i><span style="flex:1">' + label + '</span>' + (sub ? '<small style="opacity:.75">' + sub + '</small>' : '');
    b.onclick = onClick;
    return b;
  }

  function rowHeading(txt) {
    const d = document.createElement('div');
    d.className = 'chHead';
    d.textContent = txt;
    return d;
  }

  function patch(domain, payload, note) {
    ask(domain, payload, function(r){
      const m = q('#msg');
      if (!r || r.offline) { if(m) m.textContent = t('التلفزيون غير متصل','TV offline'); return; }
      if (r.locked) { if(m) m.textContent = t('مقفول: افتح الصلاحية من التلفزيون أو أوقف وضع الضيوف','Locked: allow on TV or exit Guest mode'); return; }
      if (r.ok) { if(m) m.textContent = note || t('تم الحفظ على التلفزيون','Saved on TV'); renderHubBody(); }
    });
  }

  function renderHome(box, d) {
    box.appendChild(rowHeading(t('الترحيب وصفاء الشاشة','Greeting & Pure View')));
    const inpAr = document.createElement('input');
    inpAr.placeholder = t('الاسم في التحية (عربي)','Greeting name (Arabic)');
    inpAr.value = d.name_ar || '';
    inpAr.onchange = function(){ patch('home', {name_ar: inpAr.value}); };
    box.appendChild(inpAr);
    const inpEn = document.createElement('input');
    inpEn.placeholder = t('الاسم في التحية (إنجليزي)','Greeting name (English)');
    inpEn.value = d.name_en || '';
    inpEn.onchange = function(){ patch('home', {name_en: inpEn.value}); };
    box.appendChild(inpEn);
    box.appendChild(rowChoice(t('صفاء الشاشة يبدأ بعد','Pure View starts after'), d.pure_after,
      [[0,t('أبدًا','Never')],[1,'1m'],[2,'2m'],[3,'3m'],[5,'5m']], v => patch('home',{pure_after:v})));
    box.appendChild(rowSwitch(t('إبقاء الساعة في صفاء','Keep clock in Pure View'), d.pure_keep, () => patch('home',{pure_keep:!d.pure_keep})));
    box.appendChild(rowSwitch(t('شاشة الترحيب','Welcome screen'), d.welcome_on, () => patch('home',{welcome_on:!d.welcome_on})));
    box.appendChild(rowChoice(t('مدة الترحيب','Welcome duration'), d.welcome_secs, [['2','2s'],['3','3s'],['5','5s']], v => patch('home',{welcome_secs:v})));

    box.appendChild(rowHeading(t('الكروت والدوك','Cards & Dock')));
    box.appendChild(rowSwitch(t('الكارت الذكي بدل 3 كروت','Smart Card mode'), d.smart_on, () => patch('home',{smart_on:!d.smart_on})));
    box.appendChild(rowChoice(t('ترتيب الكروت الثلاثة','Three-card order'), d.cards_order,
      [['0','1'],['1','2'],['2','3'],['3','4']], v => patch('home',{cards_order:v})));
    box.appendChild(rowChoice(t('محتوى الكارت العريض','Wide card content'), d.card3,
      [['adhkar',t('أذكار','Adhkar')],['weather',t('طقس','Weather')],['both',t('كلاهما','Both')]], v => patch('home',{card3:v})));
    box.appendChild(rowChoice(t('تبديل الكارت الذكي كل','Smart card rotation'), d.smart_every,
      [['15','15s'],['30','30s'],['60','60s'],['120','2m'],['300','5m']], v => patch('home',{smart_every:v})));
    [['smart_verse',t('آية','Verse')],['smart_adhkar',t('أذكار','Adhkar')],['smart_hadith',t('حديث','Hadith')],['smart_prayer',t('صلاة','Prayer')],['smart_weather',t('طقس','Weather')]].forEach(function(it){
      box.appendChild(rowSwitch(t('الكارت الذكي: ','Smart: ')+it[1], d[it[0]], () => { const p={}; p[it[0]]=!d[it[0]]; patch('home',p); }));
    });
    box.appendChild(rowChoice(t('الكروت فوق مشهد العمق','Cards over Depth scene'), d.depth_cards,
      [['none',t('بدون','None')],['prayer',t('صلاة','Prayer')],['verse',t('آية','Verse')],['prayer,verse',t('صلاة+آية','Prayer+Verse')],['prayer,verse,adhkar',t('الكل','All')]],
      v => patch('home',{depth_cards:v})));
    box.appendChild(rowChoice(t('أعمدة قائمة التطبيقات','All-apps columns'), d.columns,
      [['0',t('تلقائي','Auto')],['4','4'],['5','5'],['6','6'],['7','7'],['8','8']], v => patch('home',{columns:v})));
    box.appendChild(rowAction('✕', t('مسح التطبيقات المستخدمة مؤخرًا','Clear recently used apps'), '', () => patch('home',{clear_recent:true}, t('تم مسح السجل','Recent cleared'))));

    box.appendChild(rowHeading(t('تخصيص اسم وأيقونة تطبيق','Custom App Name & Icon')));
    const pkgInp = document.createElement('input');
    pkgInp.placeholder = t('معرّف الحزمة (مثل com.google.android.youtube.tv)','Package ID (e.g. com.google.android.youtube.tv)');
    box.appendChild(pkgInp);
    const nameInp = document.createElement('input');
    nameInp.placeholder = t('الاسم المخصص (اتركه فارغًا للأصلي)','Custom name (empty for original)');
    box.appendChild(nameInp);
    box.appendChild(rowAction('✓', t('حفظ التخصيص للتطبيق','Save app customization'), '', () => {
      if (pkgInp.value.trim()) patch('home',{app_meta:{pkg:pkgInp.value.trim(), name:nameInp.value.trim(), icon_only:false}});
    }));
    box.appendChild(rowAction('↺', t('استعادة الاسم والأيقونة الأصلية','Reset app to original'), '', () => {
      if (pkgInp.value.trim()) patch('home',{app_meta:{pkg:pkgInp.value.trim(), reset:true}});
    }));
  }

  function renderScenes(box, d) {
    box.appendChild(rowHeading(t('الأوضاع السريعة','Quick Scenes')));
    box.appendChild(rowSwitch(t('وضع السينما (3 ساعات)','Cinema mode (3h)'), d.cinema, () => patch('scenes',{cinema:!d.cinema})));
    box.appendChild(rowChoice(t('عدم الإزعاج','Do not disturb'), d.hush,
      [[0,t('متوقف','Off')],[1,t('ساعة','1h')],[2,t('ساعتان','2h')]], v => patch('scenes',{hush:v})));
    box.appendChild(rowAction('☽', t('تشغيل النوم الهادئ الآن','Start Calm Sleep now'), '', () => patch('scenes',{action:'sleep'}, t('بدأ النوم الهادئ','Calm Sleep started'))));
    box.appendChild(rowAction('۞', t('تشغيل مشهد القرآن','Start Quran Scene'), '', () => patch('scenes',{action:'quran'}, t('بدأ مشهد القرآن','Quran Scene started'))));
    box.appendChild(rowChoice(t('صوت الأجواء','Relax scene sound'), d.scene_sound,
      [['scene',t('المشهد','Scene')],['mix',t('خلطة','Mix')],['radio',t('إذاعة','Radio')],['reciter',t('قارئ','Reciter')],['nature',t('طبيعة','Nature')],['off',t('صامت','Off')]],
      v => patch('scenes',{scene_sound:v})));

    box.appendChild(rowHeading(t('أجواء حية (Atmosphere)','Atmosphere')));
    box.appendChild(rowSwitch(t('تفعيل الأجواء الحية','Enable Atmosphere'), d.atmo, () => patch('scenes',{atmo:!d.atmo})));
    box.appendChild(rowChoice(t('اختيار الجو','Atmosphere mood'), d.atmo_now,
      [['',t('تلقائي','Auto')],['dawn',t('فجر','Dawn')],['day',t('نهار','Day')],['sunset',t('غروب','Sunset')],['night',t('ليل','Night')],['friday',t('جمعة','Friday')],['ramadan',t('رمضان','Ramadan')],['eid',t('عيد','Eid')],['hajj',t('حج','Hajj')],['mine',t('جوّي','Mine')]],
      v => patch('scenes',{atmo_now:v})));
    [['atmo_glass',t('لون الزجاج','Glass tint')],['atmo_dim',t('إضاءة الشاشة','Screen dimmer')],['atmo_accent',t('لون التمييز','Accent color')],['atmo_weather',t('التفاعل مع المطر','Rain reaction')],['atmo_sound',t('صوت الطبيعة بالرئيسية','Home ambient sound')]].forEach(function(it){
      box.appendChild(rowSwitch(it[1], d[it[0]], () => { const p={}; p[it[0]]=!d[it[0]]; patch('scenes',p); }));
    });
    box.appendChild(rowChoice(t('موعد «جوّي»','Custom mood hours'), d.atmo_mine_time,
      [['',t('بدون','Off')],['5-8','5-8'],['12-15','12-15'],['17-20','17-20'],['20-23','20-23'],['22-6','22-6']], v => patch('scenes',{atmo_mine_time:v})));
    box.appendChild(rowAction('↺', t('إرجاع الأجواء للشكل الأصلي','Reset Atmosphere'), '', () => patch('scenes',{atmo_reset:true})));

    box.appendChild(rowHeading(t('مهل شاشة التوقف والنوم الهادئ','Saver Timing & Calm Sleep')));
    box.appendChild(rowChoice(t('شاشة التوقف تبدأ بعد','Saver starts after'), d.saver_after,
      [['0',t('أبدًا','Never')],['5','5m'],['10','10m'],['15','15m'],['30','30m']], v => patch('scenes',{saver_after:v})));
    box.appendChild(rowChoice(t('مدة عمل شاشة التوقف','Saver duration'), d.saver_run,
      [['5','5m'],['15','15m'],['30','30m'],['60','60m'],['120','2h'],['0',t('دائمًا','Always')]], v => patch('scenes',{saver_run:v})));
    box.appendChild(rowAction('▶', t('معاينة شاشة التوقف على التلفزيون','Preview Screen Saver on TV'), '', () => patch('scenes',{action:'saver_preview'})));
    box.appendChild(rowChoice(t('مدة النوم الهادئ','Sleep duration'), d.sleep_min, [['15','15m'],['30','30m'],['60','60m'],['120','2h']], v => patch('scenes',{sleep_min:v})));
    box.appendChild(rowChoice(t('صوت النوم الهادئ','Sleep sound'), d.sleep_sound,
      [['off',t('صامت','Off')],['nature',t('طبيعة','Nature')],['mix',t('خلطة','Mix')],['radio',t('إذاعة','Radio')],['reciter',t('قارئ','Reciter')]], v => patch('scenes',{sleep_sound:v})));
    [['sleep_fade',t('خفض الصوت تدريجيًا','Fade volume')],['sleep_dim',t('تعتيم الشاشة تدريجيًا','Dim screen')],['sleep_stop',t('إيقاف الصوت عند الانتهاء','Stop sound at end')],['sleep_off',t('إطفاء التلفزيون عند الانتهاء','Sleep TV at end')]].forEach(function(it){
      box.appendChild(rowSwitch(it[1], d[it[0]], () => { const p={}; p[it[0]]=!d[it[0]]; patch('scenes',p); }));
    });

    box.appendChild(rowHeading(t('صور كارت الصور ('+(d.photos?d.photos.length:0)+')','Photo Card Files ('+(d.photos?d.photos.length:0)+')')));
    let sel = [];
    try { sel = d.photo_selection ? JSON.parse(d.photo_selection) : []; } catch(e) { sel = []; }
    (d.photos || []).slice(0, 30).forEach(function(fn){
      const picked = sel.indexOf(fn) >= 0;
      box.appendChild(rowSwitch(fn, picked, function(){
        const next = picked ? sel.filter(x => x !== fn) : sel.concat([fn]);
        patch('scenes', {photo_selection: next.length ? JSON.stringify(next) : ''});
      }));
    });

    box.appendChild(rowHeading(t('خلطة الأصوات (مستوى كل صوت)','Sound Mixer Levels')));
    const mx = d.mix || {};
    [['rain',t('مطر','Rain')],['sea',t('بحر','Sea')],['birds',t('طيور','Birds')],['fire',t('نار','Fire')],['wind',t('رياح','Wind')],['night',t('ليل','Night')]].forEach(function(tr){
      box.appendChild(rowChoice(tr[1], mx[tr[0]] || 0, [[0,'0%'],[25,'25%'],[50,'50%'],[75,'75%'],[100,'100%']], function(v){
        const next = Object.assign({}, mx);
        if (v > 0) next[tr[0]] = v; else delete next[tr[0]];
        patch('scenes', {mix: next});
      }));
    });

    box.appendChild(rowHeading(t('مكتبة مشاهد العمق (تنزيل وحذف)','Depth Scenes Library (Download & Delete)')));
    (d.depth_catalog || []).forEach(function(sc){
      box.appendChild(rowAction(sc.ready ? '✓' : '⬇', t(sc.ar, sc.en), sc.ready ? t('محمّل · اضغط للحذف','Ready · tap to delete') : t('تنزيل','Download'), function(){
        if (sc.ready) {
          if (confirm(t('حذف ملفات المشهد؟','Delete scene files?'))) patch('scenes', {depth_delete: sc.id});
        } else {
          patch('scenes', {depth_download: sc.id}, t('بدأ التنزيل على التلفزيون','Download started on TV'));
        }
      }));
    });
  }

  function renderQuran(box, d) {
    box.appendChild(rowHeading(t('المصحف الشريف (سورة '+d.mushaf_surah+' · ص '+d.mushaf_page+')','Mushaf (Surah '+d.mushaf_surah+' · p.'+d.mushaf_page+')')));
    box.appendChild(rowAction('📖', t('متابعة القراءة على التلفزيون','Resume Mushaf on TV'), '', () => patch('quran',{action:'open_mushaf', surah:d.mushaf_surah, from:d.mushaf_ayah})));
    box.appendChild(rowChoice(t('نوع المصحف','Mushaf look'), d.mushaf_style,
      [['plain',t('العادي','Simple')],['print',t('الاحترافي','Professional')+(d.print_ready?' ✓':'')]], v => patch('quran',{mushaf_style:v})));
    if (!d.print_ready) {
      box.appendChild(rowAction('⬇', d.print_running ? t('جارٍ تنزيل المصحف الاحترافي '+d.print_percent+'%','Downloading Pro Mushaf '+d.print_percent+'%') : t('تنزيل المصحف الاحترافي (138 MB)','Download Pro Mushaf (138 MB)'), '', () => patch('quran',{action:'download_print'})));
    }
    box.appendChild(rowChoice(t('لون وثيم المصحف','Mushaf theme'), d.mushaf_theme3,
      [[-1,t('تلقائي','Auto')],[0,t('كلاسيك','Classic')],[1,t('ليلي','Midnight')],[2,t('زمردي','Emerald')],[3,t('ياقوتي','Sapphire')],[4,t('نقي','Minimal')],[5,t('مخطوطة','Vintage')]],
      v => patch('quran',{mushaf_theme3:v})));
    box.appendChild(rowChoice(t('طريقة العرض','Page view'), d.mushaf_view,
      [['',t('صفحتان','Two pages')],['single',t('صفحة مكبّرة','Single page')]], v => patch('quran',{mushaf_view:v})));
    box.appendChild(rowChoice(t('حركة التقليب','Page turn'), d.mushaf_turn,
      [['curl',t('طي الورقة','Curl')],['flat',t('بسيط','Flat')]], v => patch('quran',{mushaf_turn:v})));
    box.appendChild(rowChoice(t('مصدر التفسير','Tafsir book'), d.mushaf_tafsir,
      [['0',t('الميسّر','Al-Muyassar')],['1',t('المختصر','Al-Mukhtasar')]], v => patch('quran',{mushaf_tafsir:v})));
    const mushafRecs = [t('الحصري','Husary'),t('المنشاوي','Minshawi'),t('عبدالباسط','Abdul Basit'),t('العفاسي','Afasy'),t('السديس','Sudais'),t('المعيقلي','Muaiqly'),t('الشريم','Shuraym'),t('الشاطري','Shatri'),t('الحذيفي','Hudhaify'),t('العجمي','Ajamy'),t('أيوب','Ayyub'),t('جبريل','Jibreel'),t('الحصري مجوّد','Husary Muj.')];
    box.appendChild(rowChoice(t('قارئ آيات المصحف','Mushaf ayah reciter'), d.mushaf_reciter, mushafRecs.map((n,i)=>[i,n]), v => patch('quran',{mushaf_reciter:v})));

    box.appendChild(rowHeading(t('التشغيل والتلاوة والابتهالات','Now Playing & Recitation')));
    const nowTxt = d.quran_active ? d.quran_label : (d.ibtihal_active ? d.ibtihal_title : t('لا يوجد تشغيل حالي','Nothing playing'));
    box.appendChild(rowAction('▶', nowTxt, t('تشغيل/إيقاف مؤقت','Play/Pause'), () => patch('quran',{action:'toggle_play'})));
    box.appendChild(rowAction('■', t('إيقاف كل التشغيل (قرآن وابتهالات)','Stop all playback'), '', () => patch('quran',{action:'stop_all'})));
    if (d.ibtihal_active) {
      box.appendChild(rowAction('⏭', t('المقطع التالي في المشغّل','Next track'), '', () => patch('quran',{action:'ibtihal_next'})));
      box.appendChild(rowAction('⏮', t('المقطع السابق في المشغّل','Previous track'), '', () => patch('quran',{action:'ibtihal_prev'})));
    }
    box.appendChild(rowSwitch(t('تشغيل عشوائي (Shuffle)','Shuffle playback'), d.ibtihal_shuffle, () => patch('quran',{action:'ibtihal_shuffle'})));
    box.appendChild(rowChoice(t('وضع التكرار','Repeat mode'), d.ibtihal_repeat,
      [[0,t('بالترتيب','In order')],[1,t('تكرار الكل','Repeat all')],[2,t('تكرار المقطع','Repeat one')],[3,t('مقطع واحد','Just one')]],
      v => patch('quran',{action:'ibtihal_repeat', repeat:v})));
    box.appendChild(rowHeading(t('قوائم مكتبة القرآن والابتهالات','Quran & Ibtihalat Playlists')));
    const qLists = d.quran_lists || [];
    qLists.forEach(function(pl, idx){
      box.appendChild(rowAction('☰', pl.name || ('#'+(idx+1)), (pl.tracks?pl.tracks.length:0)+' '+t('مقطع','tracks'), function(){
        if (confirm(t('حذف القائمة؟','Delete playlist?'))) {
          const next = qLists.filter((_,i)=>i!==idx);
          patch('quran', {quran_lists: next});
        }
      }));
    });
    const newPl = document.createElement('input');
    newPl.placeholder = t('اسم قائمة قرآن جديدة','New Quran playlist name');
    box.appendChild(newPl);
    box.appendChild(rowAction('+', t('إنشاء قائمة قرآن','Create Quran playlist'), '', function(){
      const nm = newPl.value.trim();
      if (nm) patch('quran', {quran_lists: qLists.concat([{name:nm, tracks:[]}])});
    }));
    const quickSurahs = [[1,t('الفاتحة','Al-Fatihah')],[2,t('البقرة','Al-Baqarah')],[18,t('الكهف','Al-Kahf')],[36,t('يس','Ya-Sin')],[55,t('الرحمن','Ar-Rahman')],[67,t('الملك','Al-Mulk')]];
    box.appendChild(rowChoice(t('تشغيل سورة الآن','Play surah now'), -1, quickSurahs, s => patch('quran',{action:'play_surah', surah:s})));

    box.appendChild(rowHeading(t('ختمة البيت','Household Khatma')));
    (d.khatmas || []).forEach(function(k){
      box.appendChild(rowAction(k.current ? '★' : '○', k.title + ' (' + k.finished + '/30)', k.archived ? t('مؤرشفة','Archived') : '', () => patch('quran',{action:'khatma_select', id:k.id})));
    });
    if (d.khatma_juzs && d.khatma_juzs.length) {
      const grid = document.createElement('div');
      grid.className = 'rmChips';
      d.khatma_juzs.forEach(function(j){
        const jb = document.createElement('button');
        jb.className = j.done ? 'on' : '';
        jb.textContent = t('ج','J') + j.j + (j.who ? ' · ' + j.who : '');
        jb.onclick = function(){ patch('quran',{action:'khatma_mark', juz:j.j, read:!j.done}); };
        grid.appendChild(jb);
      });
      box.appendChild(grid);
    }
  }

  function renderPrayer(box, d) {
    box.appendChild(rowHeading(t('المواقيت والحساب ('+(d.place||'—')+')','Prayer Times & Calculation ('+(d.place||'—')+')')));
    box.appendChild(rowChoice(t('طريقة الحساب','Calculation method'), d.method,
      [['auto',t('تلقائي','Auto')],['0',t('أم القرى','Umm al-Qura')],['1',t('مصر','Egypt')],['2',t('الرابطة','MWL')],['3',t('كراتشي','Karachi')],['4',t('أمريكا الشمالية','ISNA')],['5',t('قطر','Qatar')],['6',t('الكويت','Kuwait')],['7',t('دبي','Dubai')],['8',t('الأردن','Jordan')]],
      v => patch('prayer',{method:v})));
    box.appendChild(rowChoice(t('حساب العصر','Asr juristic'), d.asr, [['1',t('الجمهور','Standard')],['2',t('الحنفي','Hanafi')]], v => patch('prayer',{asr:v})));
    box.appendChild(rowChoice(t('تعديل التاريخ الهجري','Hijri date adjustment'), d.hijri_adj, [[-2,'-2'],[-1,'-1'],[0,'0'],[1,'+1'],[2,'+2']], v => patch('prayer',{hijri_adj:v})));

    box.appendChild(rowHeading(t('فروق المواقيت بالدقائق (-30 إلى +30)','Prayer Time Offsets (min)')));
    [['adj_0',t('الفجر','Fajr')],['adj_2',t('الظهر','Dhuhr')],['adj_3',t('العصر','Asr')],['adj_4',t('المغرب','Maghrib')],['adj_5',t('العشاء','Isha')]].forEach(function(pr){
      const cur = Number(d[pr[0]] || 0);
      box.appendChild(rowChoice(pr[1] + ' (' + (cur >= 0 ? '+' : '') + cur + 'm)', cur,
        [[Math.max(-30, cur-5),'-5'],[Math.max(-30, cur-1),'-1'],[0,'0'],[Math.min(30, cur+1),'+1'],[Math.min(30, cur+5),'+5']],
        function(v){ const p={}; p[pr[0]]=v; patch('prayer', p); }));
    });

    box.appendChild(rowHeading(t('الأذان والإشعارات','Adhan & Alerts')));
    box.appendChild(rowSwitch(t('تفعيل تنبيه الصلاة','Prayer reminder'), d.alert_on, () => patch('prayer',{alert_on:!d.alert_on})));
    box.appendChild(rowChoice(t('شكل التنبيه','Alert style'), d.alert_style, [['banner',t('إشعار علوي','Banner')],['full',t('شاشة كاملة','Full screen')]], v => patch('prayer',{alert_style:v})));
    box.appendChild(rowChoice(t('صوت التنبيه','Alert sound'), d.alert_sound, [['0',t('صامت','Silent')],['1',t('نغمة قصيرة','Short tone')],['2',t('أذان كامل','Adhan')]], v => patch('prayer',{alert_sound:v})));
    box.appendChild(rowChoice(t('صوت المؤذن','Muezzin voice'), d.adhan_voice,
      [['0',t('المدينة','Madinah')],['1',t('مكة','Makkah')],['2',t('مصر','Egypt')],['3',t('الأقصى','Al-Aqsa')],['4',t('عُمان','Oman')]], v => patch('prayer',{adhan_voice:v})));
    box.appendChild(rowChoice(t('طول الأذان','Adhan length'), d.adhan_len, [['full',t('كامل','Full')],['short',t('قصير','Short')]], v => patch('prayer',{adhan_len:v})));
    box.appendChild(rowChoice(t('عند تشغيل ميديا','While media plays'), d.alert_media, [['pause',t('إيقاف مؤقت','Pause')],['silent',t('صامت','Silent')],['hide',t('إخفاء','Hide')]], v => patch('prayer',{alert_media:v})));
    box.appendChild(rowChoice(t('زجاج الإشعارات','Notice glass'), d.notice_glass, [['0',t('شفاف','Clear')],['1',t('متوسط','Medium')],['2',t('كثيف','Dense')]], v => patch('prayer',{notice_glass:v})));
    box.appendChild(rowSwitch(t('لمعة زجاج الإشعارات','Notice glass light'), d.notice_light, () => patch('prayer',{notice_light:!d.notice_light})));
    [['alert_fajr',t('الفجر','Fajr')],['alert_dhuhr',t('الظهر','Dhuhr')],['alert_asr',t('العصر','Asr')],['alert_maghrib',t('المغرب','Maghrib')],['alert_isha',t('العشاء','Isha')]].forEach(function(it){
      box.appendChild(rowSwitch(t('تنبيه صلاة ','Alert: ')+it[1], d[it[0]], () => { const p={}; p[it[0]]=!d[it[0]]; patch('prayer',p); }));
    });

    box.appendChild(rowHeading(t('قبل الأذان والإقامة','Pre-Adhan & Iqama')));
    box.appendChild(rowChoice(t('تذكير قبل الأذان','Before adhan'), d.alert_pre, [['0',t('متوقف','Off')],['5','5m'],['10','10m'],['15','15m'],['20','20m'],['30','30m']], v => patch('prayer',{alert_pre:v})));
    box.appendChild(rowSwitch(t('تذكير الإقامة','Iqama reminder'), d.alert_iqama, () => patch('prayer',{alert_iqama:!d.alert_iqama})));
    box.appendChild(rowChoice(t('موعد الإقامة','Iqama delay'), d.alert_iqama_min, [['0',t('المعتاد','Usual')],['5','5m'],['10','10m'],['15','15m'],['20','20m'],['25','25m'],['30','30m']], v => patch('prayer',{alert_iqama_min:v})));

    box.appendChild(rowHeading(t('الأذكار والطقس والمناسبات','Adhkar, Weather & Occasions')));
    box.appendChild(rowSwitch(t('تفعيل الأذكار الدورية','Periodic adhkar'), d.dhikr_on, () => patch('prayer',{dhikr_on:!d.dhikr_on})));
    box.appendChild(rowChoice(t('تكرار الأذكار كل','Adhkar every'), d.dhikr_every, [['15','15m'],['30','30m'],['60','1h'],['120','2h'],['180','3h']], v => patch('prayer',{dhikr_every:v})));
    box.appendChild(rowSwitch(t('صوت الأذكار','Adhkar sound'), d.dhikr_sound, () => patch('prayer',{dhikr_sound:!d.dhikr_sound})));
    box.appendChild(rowSwitch(t('الصلاة على النبي','Blessings on Prophet'), d.dhikr_salat, () => patch('prayer',{dhikr_salat:!d.dhikr_salat})));
    box.appendChild(rowSwitch(t('التسبيح والتهليل','Tasbeeh & Tahlil'), d.dhikr_tasbeeh, () => patch('prayer',{dhikr_tasbeeh:!d.dhikr_tasbeeh})));
    box.appendChild(rowSwitch(t('حصن المسلم: استماع فقط','Hisn: Listen only'), d.husn_listen, () => patch('prayer',{husn_listen:!d.husn_listen})));
    box.appendChild(rowSwitch(t('أيقونات الطقس','Weather icons'), d.wx_icons, () => patch('prayer',{wx_icons:!d.wx_icons})));
    box.appendChild(rowSwitch(t('حركة أيقونات الطقس','Moving weather icons'), d.wx_motion, () => patch('prayer',{wx_motion:!d.wx_motion})));
    [['mode_friday',t('وضع الجمعة','Friday mode')],['mode_ramadan',t('وضع رمضان','Ramadan mode')],['mode_eid',t('وضع العيد','Eid mode')],['mode_hajj',t('وضع ذي الحجة','Dhul Hijjah')]].forEach(function(it){
      box.appendChild(rowChoice(it[1], d[it[0]], [['auto',t('تلقائي','Auto')],['on',t('مفعّل','On')],['off',t('متوقف','Off')]], v => { const p={}; p[it[0]]=v; patch('prayer',p); }));
    });
    box.appendChild(rowSwitch(t('تنبيه السحور في رمضان','Ramadan Suhoor alert'), d.suhoor_alert, () => patch('prayer',{suhoor_alert:!d.suhoor_alert})));
  }

  function renderDevice(box, d) {
    box.appendChild(rowHeading(t('الإضافات (Addons.ALL)','Add-ons Catalog')));
    (d.addons || []).forEach(function(ad){
      const r = document.createElement('button');
      r.className = 'chRow';
      r.innerHTML = '<i>' + (ad.on ? '✓' : '○') + '</i><span style="flex:1">' + t(ad.ar, ad.en) + '</span>' + (ad.on ? '<small style="color:var(--gold)">' + t('مفعّلة','On') + '</small>' : '');
      r.onclick = () => patch('device', {addon_toggle: ad.id});
      r.oncontextmenu = (e) => { e.preventDefault(); if (ad.on) patch('device', {addon_open: ad.id}); };
      box.appendChild(r);
    });

    box.appendChild(rowHeading(t('إمكانية الوصول واللغة والساعة','Accessibility, Language & Clock')));
    box.appendChild(rowChoice(t('حجم الخط','Text size'), d.font_size, [[85,'85%'],[90,'90%'],[95,'95%'],[100,'100%'],[105,'105%'],[110,'110%']], v => patch('device',{font_size:v})));
    box.appendChild(rowSwitch(t('التنقل السلس (كبسولة)','Gliding navigation'), d.nav_motion, () => patch('device',{nav_motion:!d.nav_motion})));
    box.appendChild(rowSwitch(t('تقليل الحركة على التلفزيون','TV Reduce motion'), d.reduce_motion, () => patch('device',{reduce_motion:!d.reduce_motion})));
    box.appendChild(rowSwitch(t('تباين عالٍ','High contrast'), d.high_contrast, () => patch('device',{high_contrast:!d.high_contrast})));
    box.appendChild(rowChoice(t('لغة التلفزيون','TV Language'), d.lang, [['ar','العربية'],['en','English']], v => patch('device',{lang:v})));
    box.appendChild(rowSwitch(t('نظام 24 ساعة','24-hour clock'), d.clock24, () => patch('device',{clock24:!d.clock24})));
    box.appendChild(rowChoice(t('شكل الأرقام','Digit shape'), d.digits, [['',t('عربية ١٢٣','Arabic ١٢٣')],['en',t('إنجليزية 123','Western 123')]], v => patch('device',{digits:v})));
    box.appendChild(rowSwitch(t('الرجوع للانشر الآخر','Back to other launcher'), d.back_home, () => patch('device',{back_home:!d.back_home})));

    box.appendChild(rowHeading(t('الهاتف والرسائل والتشخيص','Phone, Messages & Diagnostics')));
    box.appendChild(rowSwitch(t('استقبال رسائل البيت','Receive house messages'), d.messages, () => patch('device',{messages:!d.messages})));
    box.appendChild(rowSwitch(t('استقبال روابط من الموبايل','Receive links from phone'), d.send, () => patch('device',{send:!d.send})));
    box.appendChild(rowChoice(t('تكرار تحفيظ الأطفال','Kids repeat count'), d.kids_repeat, [['3','3x'],['5','5x'],['7','7x']], v => patch('device',{kids_repeat:v})));
    const diag = document.createElement('div');
    diag.style.cssText = 'padding:10px;border-radius:12px;background:#0c1e24;font-size:12px;line-height:1.7;opacity:.85';
    diag.textContent = (d.model||'') + ' · Android API ' + (d.sdk||'') + ' · ' + t('المساحة الحرة ','Free ') + (d.free_mb||0) + '/' + (d.total_mb||0) + ' MB · ' + (d.tz||'');
    box.appendChild(diag);
    box.appendChild(rowAction('▤', t('المساحة والتنظيف','Storage & Cleanup'), '', () => patch('device',{action:'open_storage'})));
    box.appendChild(rowAction('⚙', t('إعداد تلفزيوني','TV Setup'), '', () => patch('device',{action:'open_setup'})));
    box.appendChild(rowAction('🔧', t('التشخيص وإصلاح المشاكل (صلّحها)','Diagnostics & Fix It'), '', () => patch('device',{action:'open_fix'})));
    box.appendChild(rowAction('📺', t('المصادر (HDMI)','TV Inputs / Sources'), '', () => patch('device',{action:'open_sources'})));

    box.appendChild(rowHeading(t('البروفايلات والأمان والنسخ الاحتياطي','Profiles, Security & Backup')));
    (d.profiles || []).forEach(function(nm, idx){
      box.appendChild(rowAction(idx === d.profile ? '★' : '○', nm, idx === d.profile ? t('نشط','Active') : (d.has_pin ? t('يتطلب PIN على التلفزيون','PIN on TV') : t('تبديل','Switch')), function(){
        if (idx !== d.profile && !d.has_pin) patch('device', {profile_switch: idx});
      }));
    });
    const secNote = document.createElement('div');
    secNote.style.cssText = 'padding:8px 10px;border-radius:12px;background:#0c1e24;font-size:12px;opacity:.85';
    secNote.textContent = (d.has_pin ? t('رمز PIN مفعّل على التلفزيون · ','TV PIN active · ') : '') + (d.admin_left > 0 ? t('صلاحية النسخ الاحتياطي مفتوحة (','Backup admin open (') + d.admin_left + 's)' : t('افتح صلاحية النسخ الاحتياطي من التلفزيون','Allow backup on TV settings'));
    box.appendChild(secNote);
    box.appendChild(rowAction('💾', t('حفظ نسخة احتياطية على التلفزيون الآن','Save backup copy on TV now'), '', () => patch('device',{action:'backup_save'})));
    const zipInp = document.createElement('input');
    zipInp.type = 'file'; zipInp.accept = '.zip'; zipInp.hidden = true;
    zipInp.onchange = function(){
      const f = zipInp.files[0]; if (!f) return;
      const fr = new FileReader();
      fr.onload = function(){
        const b64 = String(fr.result || '').split(',')[1];
        rmAsk('restore', b64, function(r){
          $('#msg').textContent = (r && r.ok) ? t('وصلت النسخة للتلفزيون. طبّقها من إعدادات التلفزيون','Backup uploaded. Apply on TV settings') : t('مقفول أو ملف غير صالح','Locked or invalid zip');
        });
      };
      fr.readAsDataURL(f);
    };
    box.appendChild(zipInp);
    box.appendChild(rowAction('⬆', t('إرسال نسخة احتياطية (.zip) للتلفزيون','Upload backup (.zip) to TV'), '', () => zipInp.click()));
  }

  function renderHubBody() {
    const body = q('#chBody');
    if (!body) return;
    body.innerHTML = '';
    const d = state[curDomain];
    if (!d) { body.innerHTML = '<div style="padding:18px;text-align:center;opacity:.7">' + t('جارٍ القراءة من التلفزيون…','Reading TV state…') + '</div>'; return; }
    if (d.offline) { body.innerHTML = '<div style="padding:18px;text-align:center;opacity:.7">' + t('التلفزيون غير متصل (معاينة فقط — اتصل بالتلفزيون لتعديل الإعدادات)','TV offline (Preview only — connect to TV to edit settings)') + '</div>'; return; }
    if (d.auth) { body.innerHTML = '<div style="padding:18px;text-align:center;opacity:.7">' + t('يلزم الاقتران بـ PIN أولًا','Pair with TV PIN first') + '</div>'; return; }
    if (curDomain === 'home') renderHome(body, d);
    else if (curDomain === 'scenes') renderScenes(body, d);
    else if (curDomain === 'quran') renderQuran(body, d);
    else if (curDomain === 'prayer') renderPrayer(body, d);
    else if (curDomain === 'device') renderDevice(body, d);
  }

  window.openControlHub = function(domain) {
    curDomain = domain || curDomain || 'home';
    let modal = q('#chModal');
    if (!modal) {
      modal = document.createElement('div');
      modal.id = 'chModal';
      modal.innerHTML = '<div id="chPanel"><div id="chTop"><span id="chTitle"></span><button id="chClose">✕</button></div><div id="chTabs"></div><div id="chBody"></div></div>';
      modal.onclick = function(e){ if (e.target === modal) modal.className = ''; };
      document.body.appendChild(modal);
      q('#chClose').onclick = function(){ modal.className = ''; };
    }
    q('#chTitle').textContent = t('مركز تحكم سِدرة الكامل','Sidra Full Control Hub');
    const tabs = q('#chTabs');
    tabs.innerHTML = '';
    DOMAINS.forEach(function(dm){
      const b = document.createElement('button');
      b.className = dm.id === curDomain ? 'on' : '';
      b.textContent = t(dm.ar, dm.en);
      b.onclick = function(){ window.openControlHub(dm.id); };
      tabs.appendChild(b);
    });
    modal.className = 'up';
    state[curDomain] = null;
    renderHubBody();
    ask(curDomain, null, function(r){
      state[curDomain] = r || {offline:true};
      renderHubBody();
    });
  };
})();
