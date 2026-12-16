let currentTab = 'identity';
let activeTool = null;
let lastOriginalUrl = null;
let lastResultUrl = null;
let lastResultTransparent = false;
let activeCompareMode = 'split';
let lastObjectUrl = null;

const STORAGE_FAVS = 'doctoolkit_favs_v3';
const STORAGE_RECENTS = 'doctoolkit_recents_v3';
const STORAGE_THEME = 'doctoolkit_theme_v3';

function getStoredList(key) {
  try { return JSON.parse(localStorage.getItem(key) || '[]'); } catch { return []; }
}
function saveStoredList(key, list) {
  try { localStorage.setItem(key, JSON.stringify(list)); } catch {}
}

const CATEGORY_META = {
  identity: { heading: 'Portraits & Identity', subtitle: 'Human background cutouts, passport sheets & official IDs' },
  images: { heading: 'Image Studio', subtitle: 'Compress, resize, scan, watermark & convert' },
  pdfs: { heading: 'PDF Workbench', subtitle: 'Compress, merge, extract, rotate & render pages' }
};

const TOOLS = {
  identity: [
    { id: 'bg_remove', icon: '<i class="ph ph-user-focus"></i>', name: 'Portrait Background Remover', desc: 'Isolate people cleanly with edge feathering & studio backdrops', badge: 'HUMAN CUTOUT', type: 'bg_remove' },
    { id: 'universal_resizer', icon: '<i class="ph ph-identification-badge"></i>', name: 'Govt Photo & Sig Resizer', desc: 'Preset sizes & KB caps for PAN, Aadhaar, DL, Voter & Exams', badge: '11 PRESETS', type: 'universal' },
    { id: 'passport_photo', icon: '<i class="ph ph-camera"></i>', name: 'Passport Photo Maker', desc: '35×45mm portraits or 4, 6, and 8-copy printable sheets', badge: '35×45MM', type: 'passport' },
    { id: 'aadhaar_merge', icon: '<i class="ph ph-cards"></i>', name: 'Merge ID Cards', desc: 'Combine front & back of any ID card cleanly', badge: '2-SIDED', type: 'aadhaar' },
    { id: 'dop_stamp', icon: '<i class="ph ph-stamp"></i>', name: 'Photo Date Stamp', desc: 'Add applicant name & photo date banner to portraits', badge: 'DOP', type: 'dop' },
    { id: 'signature_clean', icon: '<i class="ph ph-pen-nib"></i>', name: 'Signature Clean-up', desc: 'Convert handwritten signature to pure black & white or transparent PNG', badge: 'B&W / PNG', type: 'sig_clean' }
  ],
  images: [
    { id: 'compress_kb', icon: '<i class="ph ph-arrows-in"></i>', name: 'Compress Image (KB)', desc: 'Shrink file size strictly below target KB', badge: 'TARGET KB', type: 'compress' },
    { id: 'resize_exact', icon: '<i class="ph ph-arrows-out"></i>', name: 'Exact Pixel Resize', desc: 'Change dimensions to exact custom width/height', badge: 'PX', type: 'resize' },
    { id: 'crop_image', icon: '<i class="ph ph-crop"></i>', name: 'Smart Crop', desc: 'Crop to square, portrait, passport, or widescreen ratios', badge: 'RATIO', type: 'crop' },
    { id: 'rotate_image', icon: '<i class="ph ph-arrows-clockwise"></i>', name: 'Rotate & Flip', desc: 'Rotate 90°, 180°, 270° or mirror horizontally and vertically', badge: 'ORIENT', type: 'rotate' },
    { id: 'photo_enhancer', icon: '<i class="ph ph-sliders-horizontal"></i>', name: 'Photo Enhancer', desc: 'Fine-tune brightness, contrast, and color clarity', badge: 'TONE', type: 'enhance' },
    { id: 'doc_scan', icon: '<i class="ph ph-scan"></i>', name: 'Document Scanner', desc: 'Clean up photos of receipts, forms, and notes into crisp scans', badge: 'SCAN', type: 'doc_scan' },
    { id: 'watermark_image', icon: '<i class="ph ph-text-t"></i>', name: 'Watermark Studio', desc: 'Stamp custom verification or copyright text across documents', badge: 'STAMP', type: 'watermark' },
    { id: 'format_convert', icon: '<i class="ph ph-arrows-left-right"></i>', name: 'Format Converter', desc: 'Fast conversion between JPG, PNG, and WebP', badge: 'JPG / PNG', type: 'format' },
    { id: 'convert_dpi', icon: '<i class="ph ph-crosshair"></i>', name: 'DPI Modifier', desc: 'Write 200, 300, or 600 DPI print metadata into JPEGs', badge: 'DPI', type: 'dpi' }
  ],
  pdfs: [
    { id: 'pdf_compress', icon: '<i class="ph ph-file-zip"></i>', name: 'Compress PDF', desc: 'Optimize embedded pages to drastically shrink PDF size', badge: 'SHRINK', type: 'pdf_compress' },
    { id: 'pdf_merge', icon: '<i class="ph ph-files"></i>', name: 'Merge PDFs', desc: 'Combine multiple files into a single document', badge: 'COMBINE', type: 'pdf_merge' },
    { id: 'pdf_split', icon: '<i class="ph ph-scissors"></i>', name: 'Extract Pages', desc: 'Pull a specific page range into a new PDF', badge: 'RANGE', type: 'pdf_split' },
    { id: 'img_to_pdf', icon: '<i class="ph ph-images"></i>', name: 'Images to PDF', desc: 'Convert photos into standard A4 or Letter PDF pages', badge: 'A4 / PDF', type: 'img_to_pdf' },
    { id: 'pdf_to_img', icon: '<i class="ph ph-image-square"></i>', name: 'PDF to Image', desc: 'Export any PDF page as a sharp high-DPI JPG or PNG', badge: 'EXPORT', type: 'pdf_to_img' },
    { id: 'pdf_rotate', icon: '<i class="ph ph-arrows-clockwise"></i>', name: 'Rotate Document', desc: 'Turn all PDF pages 90°, 180°, or 270°', badge: 'ROTATE', type: 'pdf_rotate' },
    { id: 'pdf_remove', icon: '<i class="ph ph-minus-circle"></i>', name: 'Remove Page', desc: 'Delete a specific page from your document', badge: 'DELETE', type: 'pdf_remove' }
  ]
};

const ALL_TOOLS = [...TOOLS.identity, ...TOOLS.images, ...TOOLS.pdfs];

const themeToggle = document.getElementById('themeToggle');
const themeIcon = document.getElementById('themeIcon');
const themeText = document.getElementById('themeText');

function applyTheme(isDark) {
  document.documentElement.classList.toggle('dark', isDark);
  themeIcon.className = isDark
    ? 'ph ph-sun text-sm text-[#e2b96f]'
    : 'ph ph-moon text-sm text-[#a8792e]';
  themeText.innerText = isDark ? 'Light' : 'Dark';
  try { localStorage.setItem(STORAGE_THEME, isDark ? 'dark' : 'light'); } catch {}
}

applyTheme(localStorage.getItem(STORAGE_THEME) === 'dark');

themeToggle.addEventListener('click', () => {
  applyTheme(!document.documentElement.classList.contains('dark'));
});

document.getElementById('toolSearch').addEventListener('input', (e) => renderDashboard(e.target.value.trim().toLowerCase()));
document.getElementById('backBtn').addEventListener('click', showDashboard);
document.getElementById('portraitSpotlight').addEventListener('click', () => showWorkspace(TOOLS.identity[0]));
document.getElementById('workspacePinBtn').addEventListener('click', () => {
  if (!activeTool) return;
  toggleFavorite(activeTool.id);
  updateWorkspacePinUI();
});

document.getElementById('showSplitBtn').addEventListener('click', () => setCompareMode('split'));
document.getElementById('showResultBtn').addEventListener('click', () => setCompareMode('result'));
document.getElementById('showOriginalBtn').addEventListener('click', () => setCompareMode('original'));

['identity', 'images', 'pdfs'].forEach(tab => {
  document.getElementById(`tab-${tab}`).addEventListener('click', () => switchTab(tab));
});

function toggleFavorite(id) {
  const favs = getStoredList(STORAGE_FAVS);
  const idx = favs.indexOf(id);
  if (idx >= 0) favs.splice(idx, 1);
  else favs.unshift(id);
  saveStoredList(STORAGE_FAVS, favs);
  renderQuickAccess();
}

function recordRecent(id) {
  const recents = getStoredList(STORAGE_RECENTS).filter(x => x !== id);
  recents.unshift(id);
  saveStoredList(STORAGE_RECENTS, recents.slice(0, 6));
}

function updateWorkspacePinUI() {
  if (!activeTool) return;
  const isFav = getStoredList(STORAGE_FAVS).includes(activeTool.id);
  const icon = document.getElementById('workspacePinIcon');
  const label = document.getElementById('workspacePinLabel');
  icon.className = isFav
    ? 'ph-fill ph-bookmark-simple text-base text-[#a8792e] dark:text-[#e2b96f]'
    : 'ph ph-bookmark-simple text-base';
  label.innerText = isFav ? 'Bookmarked' : 'Bookmark';
}

function switchTab(tabKey) {
  currentTab = tabKey;
  document.querySelectorAll('.nav-btn').forEach(btn => {
    btn.classList.remove('nav-active');
    btn.classList.add('text-gray-500', 'dark:text-slate-400');
    btn.querySelector('span').classList.replace('font-semibold', 'font-medium');
    btn.querySelector('i').classList.add('opacity-80');
  });

  const activeBtn = document.getElementById(`tab-${tabKey}`);
  activeBtn.classList.remove('text-gray-500', 'dark:text-slate-400');
  activeBtn.classList.add('nav-active');
  activeBtn.querySelector('span').classList.replace('font-medium', 'font-semibold');
  activeBtn.querySelector('i').classList.remove('opacity-80');

  document.getElementById('tabHeading').innerText = CATEGORY_META[tabKey].heading;
  document.getElementById('tabSubtitle').innerText = CATEGORY_META[tabKey].subtitle;
  document.getElementById('toolSearch').value = '';
  renderDashboard();
  showDashboard();
}

function showDashboard() {
  document.getElementById('dashboardView').classList.remove('hidden');
  document.getElementById('workspaceView').classList.add('hidden');
  document.getElementById('outputArea').classList.add('hidden');
  renderQuickAccess();
}

function showWorkspace(tool) {
  activeTool = tool;
  recordRecent(tool.id);
  document.getElementById('dashboardView').classList.add('hidden');
  document.getElementById('workspaceView').classList.remove('hidden');
  document.getElementById('toolIcon').innerHTML = tool.icon;
  document.getElementById('toolTitle').innerText = tool.name;
  document.getElementById('toolDesc').innerText = tool.desc;
  document.getElementById('outputArea').classList.add('hidden');
  updateWorkspacePinUI();
  renderToolForm(tool);
}

function renderQuickAccess() {
  const sec = document.getElementById('quickAccessSection');
  const listEl = document.getElementById('quickAccessList');
  const searchVal = document.getElementById('toolSearch').value.trim();
  const favs = getStoredList(STORAGE_FAVS);
  const recents = getStoredList(STORAGE_RECENTS).filter(id => !favs.includes(id));
  const ids = [...favs, ...recents].slice(0, 6);
  if (searchVal || !ids.length) {
    sec.classList.add('hidden');
    return;
  }
  sec.classList.remove('hidden');
  listEl.innerHTML = '';
  ids.forEach(id => {
    const tool = ALL_TOOLS.find(t => t.id === id);
    if (!tool) return;
    const isFav = favs.includes(id);
    const chip = document.createElement('button');
    chip.type = 'button';
    chip.className = `inline-flex items-center gap-2 px-3 py-1.5 rounded-xl border ${
      isFav ? 'border-[#a8792e]/60 dark:border-[#e2b96f]/60' : 'border-gray-200 dark:border-slate-800'
    } bg-white dark:bg-slate-900 text-xs font-semibold hover:border-claret-600 dark:hover:border-claret-300 transition-colors`;
    chip.innerHTML = `<span class="text-claret-600 dark:text-claret-300">${tool.icon}</span><span>${tool.name}</span>`;
    chip.addEventListener('click', () => showWorkspace(tool));
    listEl.appendChild(chip);
  });
}

function renderDashboard(filterQuery = '') {
  const container = document.getElementById('toolsGrid');
  container.innerHTML = '';
  const favs = getStoredList(STORAGE_FAVS);

  const spotlight = document.getElementById('portraitSpotlight');
  spotlight.classList.toggle('hidden', !!filterQuery || currentTab !== 'identity');

  let list = TOOLS[currentTab];
  if (filterQuery) {
    document.getElementById('tabHeading').innerText = 'Search Results';
    document.getElementById('tabSubtitle').innerText = `Matching "${filterQuery}"`;
    list = ALL_TOOLS.filter(t =>
      t.name.toLowerCase().includes(filterQuery) ||
      t.desc.toLowerCase().includes(filterQuery) ||
      t.badge.toLowerCase().includes(filterQuery)
    );
  } else {
    document.getElementById('tabHeading').innerText = CATEGORY_META[currentTab].heading;
    document.getElementById('tabSubtitle').innerText = CATEGORY_META[currentTab].subtitle;
  }

  document.getElementById('toolCount').innerText = `${list.length} ${list.length === 1 ? 'Tool' : 'Tools'}`;
  renderQuickAccess();

  list.forEach(tool => {
    const isFav = favs.includes(tool.id);
    const card = document.createElement('div');
    card.className = 'p-4 flex items-center justify-between gap-3 group';
    card.innerHTML = `
      <div class="flex items-start gap-3 min-w-0">
        <div class="w-11 h-11 shrink-0 rounded-xl bg-claret-50 dark:bg-[#311924] flex items-center justify-center text-xl text-claret-600 dark:text-claret-300">
          ${tool.icon}
        </div>
        <div class="min-w-0">
          <h4 class="text-sm font-semibold leading-snug truncate">${tool.name}</h4>
          <p class="text-[11px] text-gray-500 dark:text-slate-400 line-clamp-2 mt-0.5">${tool.desc}</p>
          <span class="inline-block mt-1.5 text-[9px] font-semibold tracking-wider uppercase px-1.5 py-0.5 rounded bg-gray-100 dark:bg-slate-800 text-gray-500 dark:text-slate-400">${tool.badge}</span>
        </div>
      </div>
      <div class="flex items-center gap-1 shrink-0">
        <button type="button" class="pin-btn p-2 rounded-lg hover:bg-gray-100 dark:hover:bg-slate-800" title="Bookmark">
          <i class="${isFav ? 'ph-fill text-[#a8792e] dark:text-[#e2b96f]' : 'ph text-gray-400 dark:text-slate-500'} ph-bookmark-simple text-base"></i>
        </button>
        <i class="ph ph-caret-right text-gray-400 dark:text-slate-500 opacity-60"></i>
      </div>
    `;
    card.querySelector('.pin-btn').addEventListener('click', (e) => {
      e.stopPropagation();
      toggleFavorite(tool.id);
      renderDashboard(filterQuery);
    });
    card.addEventListener('click', () => showWorkspace(tool));
    container.appendChild(card);
  });
}

const inputClass = 'w-full text-sm p-3 rounded-xl studio-input focus:outline-none text-gray-900 dark:text-slate-100';
const labelClass = 'block text-[11px] font-semibold mb-1.5 uppercase tracking-wider text-gray-500 dark:text-slate-400';
const btnClass = 'w-full py-3 mt-2 bg-claret-600 hover:bg-claret-700 dark:bg-claret-300 dark:hover:bg-claret-200 text-white dark:text-claret-950 text-sm font-semibold rounded-xl transition-colors';

window.updateCompUI = function(selectedVal) {
  ['max', 'bal', 'hq'].forEach(id => {
    const lbl = document.getElementById(`lbl-${id}`);
    if (!lbl) return;
    lbl.className = id === selectedVal
      ? 'relative flex items-center justify-between p-4 border-2 rounded-xl cursor-pointer transition-all border-[#a8792e] dark:border-[#e2b96f] bg-[#fcf6ea] dark:bg-[#2a2114]'
      : 'relative flex items-center justify-between p-4 border rounded-xl cursor-pointer transition-all border-gray-200 dark:border-slate-700';
  });
};

function renderToolForm(tool) {
  const c = document.getElementById('toolFormContainer');
  c.innerHTML = '';

  if (tool.type === 'bg_remove') {
    c.innerHTML = `
      <div><label class="${labelClass}">Human Portrait Photo</label><input type="file" id="bgFile" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Studio Backdrop</label>
        <select id="bgBackdrop" class="${inputClass}">
          <option value="transparent">Transparent PNG</option>
          <option value="#ffffff">Studio White</option>
          <option value="#243042">Executive Slate</option>
          <option value="#dcebf7">Passport Blue</option>
          <option value="#efece6">Warm Stone</option>
          <option value="blur">Soft Background Blur</option>
        </select>
      </div>
      <div><label class="${labelClass}">Cutout Sensitivity</label><input type="range" id="bgTol" min="20" max="85" value="55" class="w-full" /></div>
      <div><label class="${labelClass}">Edge Feathering</label><input type="range" id="bgFeather" min="0" max="100" value="35" class="w-full" /></div>
      <label class="flex items-center gap-2.5 text-sm cursor-pointer"><input type="checkbox" id="bgDecontam" checked class="w-4 h-4" /> Remove edge color spill (cleaner hair &amp; shoulders)</label>
      <button id="bgSubmitBtn" onclick="processBgRemove()" class="${btnClass}">Remove Background</button>`;
  } else if (tool.type === 'universal') {
    c.innerHTML = `
      <div><label class="${labelClass}">Document Requirement</label>
        <select id="uniType" class="${inputClass}">
          <option value="pan_photo">PAN Card Photo (213×213 px)</option>
          <option value="pan_sig">PAN Card Signature (400×200 px)</option>
          <option value="aadhaar_photo">Aadhaar Update Photo (200×230 px)</option>
          <option value="dl_photo">Driving Licence Photo (420×525 px)</option>
          <option value="dl_sig">Driving Licence Signature (256×64 px)</option>
          <option value="voter_photo">Voter ID Photo (240×320 px)</option>
          <option value="voter_sig">Voter ID Signature (300×100 px)</option>
          <option value="exam_photo">Govt Exam/SSC Photo (350×450 px)</option>
          <option value="exam_sig">Govt Exam/SSC Signature (300×120 px)</option>
          <option value="us_passport">US Passport / Visa (600×600 px)</option>
          <option value="uk_eu_passport">UK / Schengen Visa (413×531 px)</option>
        </select>
      </div>
      <div><label class="${labelClass}">Source Image</label><input type="file" id="uniFile" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Optional Max File Size (KB)</label><input type="number" id="uniMaxKb" placeholder="Leave blank for max quality" class="${inputClass}" /></div>
      <button onclick="processUniversal()" class="${btnClass}">Format Document</button>`;
  } else if (tool.type === 'passport') {
    c.innerHTML = `
      <div><label class="${labelClass}">Portrait Photo</label><input type="file" id="passFile" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Output Layout</label>
        <select id="passLayout" class="${inputClass}">
          <option value="single">Single 35×45mm Portrait (413×531 px)</option>
          <option value="sheet4">4-Copy Print Sheet (2×2)</option>
          <option value="sheet6">6-Copy Print Sheet (2×3)</option>
          <option value="sheet8">8-Copy Print Sheet (2×4)</option>
        </select>
      </div>
      <button onclick="processPassport()" class="${btnClass}">Generate Passport Photo</button>`;
  } else if (tool.type === 'aadhaar') {
    c.innerHTML = `
      <div><label class="${labelClass}">Front Side Image</label><input type="file" id="aadhFront" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Back Side Image</label><input type="file" id="aadhBack" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Layout</label>
        <select id="aadhLayout" class="${inputClass}"><option value="vertical">Vertical Stack</option><option value="horizontal">Side by Side</option></select>
      </div>
      <button onclick="processAadhaar()" class="${btnClass}">Merge ID Cards</button>`;
  } else if (tool.type === 'dop') {
    const today = new Date().toISOString().split('T')[0];
    c.innerHTML = `
      <div><label class="${labelClass}">Portrait Photo</label><input type="file" id="dopFile" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Applicant Name</label><input type="text" id="dopName" placeholder="e.g. AARAV SHARMA" class="${inputClass} uppercase" /></div>
      <div><label class="${labelClass}">Date</label><input type="text" id="dopDate" value="${today}" class="${inputClass}" /></div>
      <button onclick="processDOP()" class="${btnClass}">Stamp Photo</button>`;
  } else if (tool.type === 'sig_clean') {
    c.innerHTML = `
      <div><label class="${labelClass}">Signature Photo</label><input type="file" id="sigFile" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Ink Threshold</label><input type="range" id="sigThreshold" min="50" max="220" value="135" class="w-full" /></div>
      <label class="flex items-center gap-2.5 text-sm cursor-pointer"><input type="checkbox" id="sigTrans" class="w-4 h-4" /> Transparent background (PNG)</label>
      <button onclick="processSigClean()" class="${btnClass}">Clean Signature</button>`;
  } else if (tool.type === 'compress') {
    c.innerHTML = `
      <div><label class="${labelClass}">Source Image</label><input type="file" id="compFile" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Target Size (KB)</label><input type="number" id="compTarget" value="50" class="${inputClass}" /></div>
      <button onclick="processCompressKB()" class="${btnClass}">Compress Image</button>`;
  } else if (tool.type === 'resize') {
    c.innerHTML = `
      <div><label class="${labelClass}">Source Image</label><input type="file" id="resFile" accept="image/*" class="${inputClass}" /></div>
      <div class="grid grid-cols-2 gap-3">
        <div><label class="${labelClass}">Width (px)</label><input type="number" id="resW" value="800" class="${inputClass}" /></div>
        <div><label class="${labelClass}">Height (px)</label><input type="number" id="resH" value="800" class="${inputClass}" /></div>
      </div>
      <button onclick="processExactResize()" class="${btnClass}">Resize Image</button>`;
  } else if (tool.type === 'crop') {
    c.innerHTML = `
      <div><label class="${labelClass}">Source Image</label><input type="file" id="cropFile" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Aspect Ratio</label>
        <select id="cropRatio" class="${inputClass}">
          <option value="1:1">1:1 Square</option><option value="3:4">3:4 Portrait</option>
          <option value="4:3">4:3 Landscape</option><option value="35:45">35:45 Passport</option><option value="16:9">16:9 Wide</option>
        </select>
      </div>
      <button onclick="processCrop()" class="${btnClass}">Crop Image</button>`;
  } else if (tool.type === 'rotate') {
    c.innerHTML = `
      <div><label class="${labelClass}">Source Image</label><input type="file" id="rotFile" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Orientation</label>
        <select id="rotAngle" class="${inputClass}">
          <option value="90">90° Clockwise</option><option value="180">180° Turn</option>
          <option value="270">270° Counter-clockwise</option><option value="flipH">Flip Horizontal</option><option value="flipV">Flip Vertical</option>
        </select>
      </div>
      <button onclick="processRotate()" class="${btnClass}">Apply Orientation</button>`;
  } else if (tool.type === 'enhance') {
    c.innerHTML = `
      <div><label class="${labelClass}">Source Photo</label><input type="file" id="enhFile" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Brightness</label><input type="range" id="enhBright" min="70" max="145" value="110" class="w-full" /></div>
      <div><label class="${labelClass}">Contrast</label><input type="range" id="enhContrast" min="75" max="155" value="115" class="w-full" /></div>
      <div><label class="${labelClass}">Saturation</label><input type="range" id="enhSat" min="50" max="155" value="110" class="w-full" /></div>
      <button onclick="processEnhance()" class="${btnClass}">Enhance Photo</button>`;
  } else if (tool.type === 'doc_scan') {
    c.innerHTML = `
      <div><label class="${labelClass}">Document Photo</label><input type="file" id="scanFile" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Scan Profile</label>
        <select id="scanMode" class="${inputClass}">
          <option value="bw">Crisp B&W Scan</option><option value="gray">Clean Grayscale</option><option value="color">Vivid Document</option>
        </select>
      </div>
      <button onclick="processDocScan()" class="${btnClass}">Scan Document</button>`;
  } else if (tool.type === 'watermark') {
    c.innerHTML = `
      <div><label class="${labelClass}">Source Image</label><input type="file" id="wmFile" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Watermark Text</label><input type="text" id="wmText" value="FOR VERIFICATION ONLY" class="${inputClass}" /></div>
      <div class="grid grid-cols-2 gap-3">
        <div><label class="${labelClass}">Placement</label><select id="wmPlace" class="${inputClass}"><option value="tile">Diagonal Pattern</option><option value="center">Centered</option><option value="corner">Bottom Right</option></select></div>
        <div><label class="${labelClass}">Ink Color</label><select id="wmColor" class="${inputClass}"><option value="#7a1f3d">Deep Claret</option><option value="#1c171b">Charcoal</option><option value="#ffffff">Pure White</option><option value="#b42318">Stamp Red</option></select></div>
      </div>
      <div><label class="${labelClass}">Opacity</label><input type="range" id="wmAlpha" min="15" max="85" value="38" class="w-full" /></div>
      <button onclick="processWatermark()" class="${btnClass}">Apply Watermark</button>`;
  } else if (tool.type === 'format') {
    c.innerHTML = `
      <div><label class="${labelClass}">Source Image</label><input type="file" id="fmtFile" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Convert To</label><select id="fmtTarget" class="${inputClass}"><option value="image/jpeg">JPG</option><option value="image/png">PNG</option><option value="image/webp">WebP</option></select></div>
      <button onclick="processFormat()" class="${btnClass}">Convert Format</button>`;
  } else if (tool.type === 'dpi') {
    c.innerHTML = `
      <div><label class="${labelClass}">Source Image</label><input type="file" id="dpiFile" accept="image/*" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Target DPI</label><select id="dpiVal" class="${inputClass}"><option value="200">200 DPI</option><option value="300" selected>300 DPI</option><option value="600">600 DPI</option></select></div>
      <button onclick="processDPI()" class="${btnClass}">Write DPI Metadata</button>`;
  } else if (tool.type === 'pdf_compress') {
    c.innerHTML = `
      <div>
        <label class="${labelClass}">Compression Level</label>
        <div class="space-y-2.5">
          <label class="relative flex items-center justify-between p-4 border rounded-xl cursor-pointer border-gray-200 dark:border-slate-700" id="lbl-max">
            <div class="flex items-center gap-3"><input type="radio" name="compLevel" value="max" onchange="updateCompUI(this.value)" /><div><div class="font-semibold text-sm">Maximum Compression</div><div class="text-xs text-gray-500 dark:text-slate-400">Smallest size for strict upload caps</div></div></div>
            <span class="gold-badge text-[10px] font-bold px-2.5 py-1 rounded-full">~70%</span>
          </label>
          <label class="relative flex items-center justify-between p-4 border-2 rounded-xl cursor-pointer border-[#a8792e] dark:border-[#e2b96f] bg-[#fcf6ea] dark:bg-[#2a2114]" id="lbl-bal">
            <div class="flex items-center gap-3"><input type="radio" name="compLevel" value="bal" checked onchange="updateCompUI(this.value)" /><div><div class="font-semibold text-sm">Balanced</div><div class="text-xs text-gray-500 dark:text-slate-400">Clear text with major size reduction</div></div></div>
            <span class="gold-badge text-[10px] font-bold px-2.5 py-1 rounded-full">~50%</span>
          </label>
          <label class="relative flex items-center justify-between p-4 border rounded-xl cursor-pointer border-gray-200 dark:border-slate-700" id="lbl-hq">
            <div class="flex items-center gap-3"><input type="radio" name="compLevel" value="hq" onchange="updateCompUI(this.value)" /><div><div class="font-semibold text-sm">High Quality</div><div class="text-xs text-gray-500 dark:text-slate-400">Print clarity, moderate reduction</div></div></div>
            <span class="gold-badge text-[10px] font-bold px-2.5 py-1 rounded-full">~30%</span>
          </label>
        </div>
      </div>
      <div><label class="${labelClass}">Source PDF</label><input type="file" id="pdfCompFile" accept="application/pdf" class="${inputClass}" /></div>
      <button onclick="processPDFCompress()" class="${btnClass}">Compress PDF</button>`;
  } else if (tool.type === 'pdf_merge') {
    c.innerHTML = `
      <div><label class="${labelClass}">Select PDFs (2+)</label><input type="file" id="pdfMergeFiles" accept="application/pdf" multiple class="${inputClass}" /></div>
      <button onclick="processPDFMerge()" class="${btnClass}">Merge PDFs</button>`;
  } else if (tool.type === 'pdf_split') {
    c.innerHTML = `
      <div><label class="${labelClass}">Source PDF</label><input type="file" id="pdfSplitFile" accept="application/pdf" class="${inputClass}" /></div>
      <div class="grid grid-cols-2 gap-3">
        <div><label class="${labelClass}">Start Page</label><input type="number" id="splitStart" value="1" min="1" class="${inputClass}" /></div>
        <div><label class="${labelClass}">End Page</label><input type="number" id="splitEnd" value="1" min="1" class="${inputClass}" /></div>
      </div>
      <button onclick="processPDFSplit()" class="${btnClass}">Extract Pages</button>`;
  } else if (tool.type === 'img_to_pdf') {
    c.innerHTML = `
      <div><label class="${labelClass}">Select Images (JPG/PNG)</label><input type="file" id="imgPdfFiles" accept="image/jpeg, image/png" multiple class="${inputClass}" /></div>
      <button onclick="processImagesToPDF()" class="${btnClass}">Create PDF</button>`;
  } else if (tool.type === 'pdf_to_img') {
    c.innerHTML = `
      <div><label class="${labelClass}">Source PDF</label><input type="file" id="pdfImgFile" accept="application/pdf" class="${inputClass}" /></div>
      <div class="grid grid-cols-2 gap-3">
        <div><label class="${labelClass}">Page Number</label><input type="number" id="pdfImgPage" value="1" min="1" class="${inputClass}" /></div>
        <div><label class="${labelClass}">Format</label><select id="pdfImgFmt" class="${inputClass}"><option value="image/jpeg">JPG</option><option value="image/png">PNG</option></select></div>
      </div>
      <button onclick="processPDFToImage()" class="${btnClass}">Export Page as Image</button>`;
  } else if (tool.type === 'pdf_rotate') {
    c.innerHTML = `
      <div><label class="${labelClass}">Source PDF</label><input type="file" id="pdfRotFile" accept="application/pdf" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Angle</label><select id="pdfRotAngle" class="${inputClass}"><option value="90">90° Clockwise</option><option value="180">180° Turn</option><option value="270">270° Counter-clockwise</option></select></div>
      <button onclick="processPDFRotate()" class="${btnClass}">Rotate PDF</button>`;
  } else if (tool.type === 'pdf_remove') {
    c.innerHTML = `
      <div><label class="${labelClass}">Source PDF</label><input type="file" id="pdfRemoveFile" accept="application/pdf" class="${inputClass}" /></div>
      <div><label class="${labelClass}">Page Number to Delete</label><input type="number" id="pdfRemovePage" value="1" min="1" class="${inputClass}" /></div>
      <button onclick="processPDFRemove()" class="${btnClass}">Remove Page</button>`;
  }
}

function renderSplitWipe(preview) {
  preview.innerHTML = `
    <div class="wipe-frame" id="wipeFrame">
      <div class="wipe-layer ${lastResultTransparent ? 'checker-bg' : ''}">
        <img src="${lastResultUrl}" alt="Processed result" />
      </div>
      <div class="wipe-layer wipe-before" id="wipeBefore">
        <img src="${lastOriginalUrl}" alt="Original photo" />
      </div>
      <div class="wipe-divider" id="wipeDivider"></div>
      <div class="wipe-handle" id="wipeHandle"><i class="ph ph-arrows-left-right text-base"></i></div>
      <span class="absolute top-2.5 left-2.5 px-2 py-0.5 rounded bg-[#2b121d]/85 text-[#fbf9f6] text-[9.5px] font-semibold tracking-wider pointer-events-none">BEFORE</span>
      <span class="absolute top-2.5 right-2.5 px-2 py-0.5 rounded bg-claret-600/90 text-white text-[9.5px] font-semibold tracking-wider pointer-events-none">AFTER</span>
    </div>
  `;
  const frame = document.getElementById('wipeFrame');
  const beforeEl = document.getElementById('wipeBefore');
  const divider = document.getElementById('wipeDivider');
  const handle = document.getElementById('wipeHandle');

  let dragging = false;
  const updatePos = (clientX) => {
    const rect = frame.getBoundingClientRect();
    const pct = Math.min(94, Math.max(6, ((clientX - rect.left) / Math.max(1, rect.width)) * 100));
    beforeEl.style.clipPath = `inset(0 ${100 - pct}% 0 0)`;
    divider.style.left = `${pct}%`;
    handle.style.left = `${pct}%`;
  };
  frame.addEventListener('pointerdown', (e) => {
    dragging = true;
    frame.setPointerCapture(e.pointerId);
    updatePos(e.clientX);
  });
  frame.addEventListener('pointermove', (e) => { if (dragging) updatePos(e.clientX); });
  frame.addEventListener('pointerup', () => { dragging = false; });
  frame.addEventListener('pointercancel', () => { dragging = false; });
}

function setCompareMode(mode) {
  activeCompareMode = mode;
  const preview = document.getElementById('previewContainer');
  const activeCls = 'px-3 py-1 rounded-md bg-claret-600 dark:bg-claret-300 text-white dark:text-claret-950';
  const idleCls = 'px-3 py-1 rounded-md text-gray-500 dark:text-slate-400';

  document.getElementById('showSplitBtn').className = mode === 'split' ? activeCls : idleCls;
  document.getElementById('showResultBtn').className = mode === 'result' ? activeCls : idleCls;
  document.getElementById('showOriginalBtn').className = mode === 'original' ? activeCls : idleCls;

  if (mode === 'split' && lastOriginalUrl) {
    preview.classList.remove('checker-bg');
    renderSplitWipe(preview);
    return;
  }

  preview.innerHTML = '';
  const showOrig = mode === 'original' && !!lastOriginalUrl;
  preview.classList.toggle('checker-bg', !showOrig && lastResultTransparent);
  const img = new Image();
  img.src = showOrig ? lastOriginalUrl : lastResultUrl;
  img.className = 'max-h-64 object-contain rounded';
  preview.appendChild(img);
}

function showResult(dataUrl, filename, isPdf = false, opts = {}) {
  if (lastObjectUrl && lastObjectUrl !== dataUrl) {
    try { URL.revokeObjectURL(lastObjectUrl); } catch {}
    lastObjectUrl = null;
  }
  if (dataUrl.startsWith('blob:')) lastObjectUrl = dataUrl;

  const output = document.getElementById('outputArea');
  const preview = document.getElementById('previewContainer');
  const dlBtn = document.getElementById('downloadBtn');
  const compareWrap = document.getElementById('compareToggleWrap');
  const metaEl = document.getElementById('outputMeta');

  lastResultUrl = dataUrl;
  lastOriginalUrl = opts.originalUrl || null;
  lastResultTransparent = !!opts.transparent;
  metaEl.innerText = opts.meta || '';

  preview.innerHTML = '';
  compareWrap.classList.toggle('hidden', isPdf || !lastOriginalUrl);

  if (isPdf) {
    preview.classList.remove('checker-bg');
    preview.innerHTML = '<div class="py-8 text-center text-sm text-gray-600 dark:text-slate-300 font-medium"><i class="ph ph-file-pdf text-2xl align-middle mr-1 text-claret-600 dark:text-claret-300"></i> PDF ready to save</div>';
  } else if (lastOriginalUrl) {
    setCompareMode('split');
  } else {
    setCompareMode('result');
  }

  dlBtn.href = dataUrl;
  dlBtn.download = filename;
  output.classList.remove('hidden');
}

function loadImage(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => resolve({ img, dataUrl: reader.result });
      img.onerror = reject;
      img.src = reader.result;
    };
    reader.onerror = reject;
    reader.readAsDataURL(file);
  });
}

function readFileAsArrayBuffer(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(reader.result);
    reader.onerror = () => reject(new Error('Failed to read file.'));
    reader.readAsArrayBuffer(file);
  });
}

function drawCenterCropped(ctx, img, targetW, targetH) {
  let sw = img.width;
  let sh = (img.width * targetH) / targetW;
  if (sh > img.height) {
    sh = img.height;
    sw = (img.height * targetW) / targetH;
  }
  const sx = (img.width - sw) / 2;
  const sy = (img.height - sh) / 2;
  ctx.drawImage(img, sx, sy, sw, sh, 0, 0, targetW, targetH);
}

let selfieSegmenterInstance = null;

async function runPortraitSegmentation(sourceCanvas) {
  if (typeof window.SelfieSegmentation !== 'function') return null;
  try {
    if (!selfieSegmenterInstance) {
      selfieSegmenterInstance = new window.SelfieSegmentation({
        locateFile: (file) => `https://cdn.jsdelivr.net/npm/@mediapipe/selfie_segmentation/${file}`
      });
      selfieSegmenterInstance.setOptions({ modelSelection: 1 });
    }
    return await new Promise((resolve, reject) => {
      const timeout = setTimeout(() => reject(new Error('Segmentation timeout')), 12000);
      selfieSegmenterInstance.onResults((results) => {
        clearTimeout(timeout);
        if (!results || !results.segmentationMask) {
          resolve(null);
          return;
        }
        const maskCanvas = document.createElement('canvas');
        maskCanvas.width = sourceCanvas.width;
        maskCanvas.height = sourceCanvas.height;
        const mctx = maskCanvas.getContext('2d');
        mctx.drawImage(results.segmentationMask, 0, 0, sourceCanvas.width, sourceCanvas.height);
        const mData = mctx.getImageData(0, 0, sourceCanvas.width, sourceCanvas.height).data;
        const alpha = new Float32Array(sourceCanvas.width * sourceCanvas.height);
        for (let i = 0; i < alpha.length; i++) {
          alpha[i] = mData[i * 4] / 255.0;
        }
        resolve(alpha);
      });
      selfieSegmenterInstance.send({ image: sourceCanvas }).catch((err) => {
        clearTimeout(timeout);
        reject(err);
      });
    });
  } catch {
    return null;
  }
}

function boxMeanFloat(src, w, h, radius) {
  const tmp = new Float32Array(w * h);
  const dst = new Float32Array(w * h);
  for (let y = 0; y < h; y++) {
    const row = y * w;
    let sum = 0;
    const initEnd = Math.min(w - 1, radius);
    for (let x = 0; x <= initEnd; x++) sum += src[row + x];
    let count = initEnd + 1;
    tmp[row] = sum / count;
    for (let x = 1; x < w; x++) {
      const addX = x + radius;
      const remX = x - radius - 1;
      if (addX < w) { sum += src[row + addX]; count++; }
      if (remX >= 0) { sum -= src[row + remX]; count--; }
      tmp[row + x] = sum / count;
    }
  }
  for (let x = 0; x < w; x++) {
    let sum = 0;
    const initEnd = Math.min(h - 1, radius);
    for (let y = 0; y <= initEnd; y++) sum += tmp[y * w + x];
    let count = initEnd + 1;
    dst[x] = sum / count;
    for (let y = 1; y < h; y++) {
      const addY = y + radius;
      const remY = y - radius - 1;
      if (addY < h) { sum += tmp[addY * w + x]; count++; }
      if (remY >= 0) { sum -= tmp[remY * w + x]; count--; }
      dst[y * w + x] = sum / count;
    }
  }
  return dst;
}

function guidedRefineAlpha(guide, alpha, w, h, radius, eps) {
  const n = w * h;
  const meanI = boxMeanFloat(guide, w, h, radius);
  const meanP = boxMeanFloat(alpha, w, h, radius);
  const ip = new Float32Array(n);
  const ii = new Float32Array(n);
  for (let i = 0; i < n; i++) {
    ip[i] = guide[i] * alpha[i];
    ii[i] = guide[i] * guide[i];
  }
  const meanIP = boxMeanFloat(ip, w, h, radius);
  const meanII = boxMeanFloat(ii, w, h, radius);
  const a = new Float32Array(n);
  const b = new Float32Array(n);
  for (let i = 0; i < n; i++) {
    const varI = Math.max(0, meanII[i] - meanI[i] * meanI[i]);
    const covIP = meanIP[i] - meanI[i] * meanP[i];
    a[i] = covIP / (varI + eps);
    b[i] = meanP[i] - a[i] * meanI[i];
  }
  const meanA = boxMeanFloat(a, w, h, radius);
  const meanB = boxMeanFloat(b, w, h, radius);
  const out = new Float32Array(n);
  for (let i = 0; i < n; i++) {
    const v = meanA[i] * guide[i] + meanB[i];
    out[i] = v < 0 ? 0 : v > 1 ? 1 : v;
  }
  return out;
}

function fallbackBorderAlpha(d, w, h, sensitivity, featherPct) {
  let sr = 0, sg = 0, sb = 0, n = 0;
  for (let x = 0; x < w; x += Math.max(1, Math.floor(w / 40))) {
    for (const y of [0, h - 1]) {
      const i = (y * w + x) * 4;
      sr += d[i]; sg += d[i + 1]; sb += d[i + 2]; n++;
    }
  }
  const rr = sr / n, rg = sg / n, rb = sb / n;
  const tol = 22 + sensitivity * 58;
  const feather = 4 + featherPct * 24;
  const softLimit = tol + feather;
  const visited = new Uint8Array(w * h);
  const queue = [];
  const dist = (idx) => {
    const i = idx * 4;
    return Math.hypot(d[i] - rr, d[i + 1] - rg, d[i + 2] - rb);
  };
  const tryPush = (idx) => {
    if (!visited[idx] && dist(idx) <= softLimit) { visited[idx] = 1; queue.push(idx); }
  };
  for (let x = 0; x < w; x++) { tryPush(x); tryPush((h - 1) * w + x); }
  for (let y = 0; y < h; y++) { tryPush(y * w); tryPush(y * w + w - 1); }
  let head = 0;
  while (head < queue.length) {
    const cur = queue[head++];
    const cx = cur % w, cy = Math.floor(cur / w);
    if (cx > 0) tryPush(cur - 1);
    if (cx < w - 1) tryPush(cur + 1);
    if (cy > 0) tryPush(cur - w);
    if (cy < h - 1) tryPush(cur + w);
  }
  const alpha = new Float32Array(w * h);
  for (let i = 0; i < w * h; i++) {
    if (!visited[i]) {
      alpha[i] = 1.0;
    } else {
      const dd = dist(i);
      if (dd <= tol) alpha[i] = 0.0;
      else {
        const t = Math.min(1, Math.max(0, (dd - tol) / feather));
        alpha[i] = t * t * (3 - 2 * t);
      }
    }
  }
  return alpha;
}

async function processBgRemove() {
  const file = document.getElementById('bgFile').files[0];
  if (!file) return alert('Select a portrait photo first.');
  const btn = document.getElementById('bgSubmitBtn');
  const origLabel = btn ? btn.innerText : 'Remove Background';
  if (btn) { btn.disabled = true; btn.innerText = 'Isolating subject…'; }

  try {
    const backdrop = document.getElementById('bgBackdrop').value;
    const sensitivity = parseInt(document.getElementById('bgTol').value, 10) / 100;
    const featherPct = parseInt(document.getElementById('bgFeather').value, 10) / 100;
    const decontam = document.getElementById('bgDecontam')?.checked ?? true;

    const { img, dataUrl } = await loadImage(file);
    const maxEdge = 1280;
    const scale = Math.min(1, maxEdge / Math.max(img.width, img.height));
    const w = Math.max(1, Math.round(img.width * scale));
    const h = Math.max(1, Math.round(img.height * scale));

    const srcCanvas = document.createElement('canvas');
    srcCanvas.width = w; srcCanvas.height = h;
    const sctx = srcCanvas.getContext('2d');
    sctx.drawImage(img, 0, 0, w, h);

    const imgData = sctx.getImageData(0, 0, w, h);
    const d = imgData.data;

    let alpha = await runPortraitSegmentation(srcCanvas);
    if (!alpha) {
      alpha = fallbackBorderAlpha(d, w, h, sensitivity, featherPct);
    } else {
      // Luminance-guided edge snapping + S-curve calibration
      const guide = new Float32Array(w * h);
      for (let i = 0; i < w * h; i++) {
        const p = i * 4;
        guide[i] = (0.299 * d[p] + 0.587 * d[p + 1] + 0.114 * d[p + 2]) / 255.0;
      }
      const radius = Math.max(4, Math.min(14, Math.round(Math.min(w, h) * 0.008)));
      alpha = guidedRefineAlpha(guide, alpha, w, h, radius, 0.0012);

      const center = 0.72 - sensitivity * 0.42;
      const halfBand = 0.04 + featherPct * 0.14;
      const low = Math.max(0.02, center - halfBand);
      const high = Math.min(0.98, center + halfBand);
      const inv = 1 / Math.max(0.001, high - low);
      for (let i = 0; i < alpha.length; i++) {
        const t = Math.min(1, Math.max(0, (alpha[i] - low) * inv));
        alpha[i] = t * t * (3 - 2 * t);
      }
    }

    // Foreground color decontamination along semi-transparent hair/collar edge
    const outData = new Uint8ClampedArray(d);
    if (decontam) {
      for (let y = 0; y < h; y++) {
        for (let x = 0; x < w; x++) {
          const idx = y * w + x;
          const a = alpha[idx];
          if (a <= 0.02 || a >= 0.96) continue;
          let sr = 0, sg = 0, sb = 0, sw = 0;
          for (let dy = -3; dy <= 3; dy++) {
            const ny = y + dy;
            if (ny < 0 || ny >= h) continue;
            for (let dx = -3; dx <= 3; dx++) {
              const nx = x + dx;
              if (nx < 0 || nx >= w) continue;
              const nIdx = ny * w + nx;
              if (alpha[nIdx] >= 0.94) {
                const wgt = 1 / (1 + dx * dx + dy * dy);
                const np = nIdx * 4;
                sr += d[np] * wgt; sg += d[np + 1] * wgt; sb += d[np + 2] * wgt; sw += wgt;
              }
            }
          }
          if (sw > 0) {
            const p = idx * 4;
            const blend = (1 - a) * 0.85;
            outData[p] = Math.round(d[p] * (1 - blend) + (sr / sw) * blend);
            outData[p + 1] = Math.round(d[p + 1] * (1 - blend) + (sg / sw) * blend);
            outData[p + 2] = Math.round(d[p + 2] * (1 - blend) + (sb / sw) * blend);
          }
        }
      }
    }

    for (let i = 0; i < alpha.length; i++) {
      outData[i * 4 + 3] = Math.round(alpha[i] * 255);
    }

    const fgCanvas = document.createElement('canvas');
    fgCanvas.width = w; fgCanvas.height = h;
    fgCanvas.getContext('2d').putImageData(new ImageData(outData, w, h), 0, 0);

    if (backdrop === 'transparent') {
      showResult(fgCanvas.toDataURL('image/png'), 'portrait_cutout.png', false, { originalUrl: dataUrl, transparent: true, meta: `${w}×${h} px • PNG` });
    } else if (backdrop === 'blur') {
      const out = document.createElement('canvas');
      out.width = w; out.height = h;
      const octx = out.getContext('2d');
      octx.filter = 'blur(14px)';
      octx.drawImage(srcCanvas, 0, 0, w, h);
      octx.filter = 'none';
      octx.drawImage(fgCanvas, 0, 0);
      showResult(out.toDataURL('image/jpeg', 0.95), 'portrait_soft_blur.jpg', false, { originalUrl: dataUrl, meta: `Soft Blur • ${w}×${h} px` });
    } else {
      const out = document.createElement('canvas');
      out.width = w; out.height = h;
      const octx = out.getContext('2d');
      octx.fillStyle = backdrop;
      octx.fillRect(0, 0, w, h);
      octx.drawImage(fgCanvas, 0, 0);
      showResult(out.toDataURL('image/jpeg', 0.95), 'portrait_backdrop.jpg', false, { originalUrl: dataUrl, meta: `${w}×${h} px • JPG` });
    }
  } finally {
    if (btn) { btn.disabled = false; btn.innerText = origLabel; }
  }
}

async function processUniversal() {
  const file = document.getElementById('uniFile').files[0];
  if (!file) return alert('Select an image first.');
  const type = document.getElementById('uniType').value;
  const maxKb = parseInt(document.getElementById('uniMaxKb').value, 10);
  const specs = {
    pan_photo: { w: 213, h: 213 }, pan_sig: { w: 400, h: 200 }, aadhaar_photo: { w: 200, h: 230 },
    dl_photo: { w: 420, h: 525 }, dl_sig: { w: 256, h: 64 }, voter_photo: { w: 240, h: 320 },
    voter_sig: { w: 300, h: 100 }, exam_photo: { w: 350, h: 450 }, exam_sig: { w: 300, h: 120 },
    us_passport: { w: 600, h: 600 }, uk_eu_passport: { w: 413, h: 531 }
  };
  const dim = specs[type];
  const { img, dataUrl } = await loadImage(file);
  const canvas = document.createElement('canvas');
  canvas.width = dim.w; canvas.height = dim.h;
  const ctx = canvas.getContext('2d');
  ctx.fillStyle = '#FFFFFF'; ctx.fillRect(0, 0, dim.w, dim.h);

  if (type.endsWith('_sig')) {
    const scale = Math.min(dim.w / img.width, dim.h / img.height);
    const dw = img.width * scale, dh = img.height * scale;
    ctx.drawImage(img, (dim.w - dw) / 2, (dim.h - dh) / 2, dw, dh);
  } else {
    drawCenterCropped(ctx, img, dim.w, dim.h);
  }

  let q = 0.95;
  let out = canvas.toDataURL('image/jpeg', q);
  if (maxKb > 0) {
    while ((out.length * 0.75) / 1024 > maxKb && q > 0.08) {
      q = Math.max(0.05, q - 0.05);
      out = canvas.toDataURL('image/jpeg', q);
    }
  }
  showResult(out, `${type}.jpg`, false, { originalUrl: dataUrl, meta: `${dim.w}×${dim.h} px` });
}

async function processPassport() {
  const file = document.getElementById('passFile').files[0];
  if (!file) return alert('Select a portrait first.');
  const layout = document.getElementById('passLayout').value;
  const { img, dataUrl } = await loadImage(file);

  const portraitCanvas = document.createElement('canvas');
  portraitCanvas.width = 413; portraitCanvas.height = 531;
  const pctx = portraitCanvas.getContext('2d');
  pctx.fillStyle = '#FFFFFF'; pctx.fillRect(0, 0, 413, 531);
  drawCenterCropped(pctx, img, 413, 531);

  if (layout === 'single') {
    showResult(portraitCanvas.toDataURL('image/jpeg', 0.95), 'passport.jpg', false, { originalUrl: dataUrl, meta: '413×531 px' });
    return;
  }

  const canvas = document.createElement('canvas');
  const ctx = canvas.getContext('2d');
  canvas.width = 1200; canvas.height = 1800;
  ctx.fillStyle = '#FFFFFF'; ctx.fillRect(0, 0, 1200, 1800);
  const cfg = { sheet4: [2, 2, 460, 591], sheet6: [2, 3, 350, 450], sheet8: [2, 4, 310, 398] }[layout];
  const [cols, rows, cw, ch] = cfg;
  const gx = Math.floor((1200 - cols * cw) / (cols + 1));
  const gy = Math.floor((1800 - rows * ch) / (rows + 1));
  ctx.strokeStyle = '#CCCCCC';
  for (let r = 0; r < rows; r++) {
    for (let col = 0; col < cols; col++) {
      const x = gx + col * (cw + gx), y = gy + r * (ch + gy);
      ctx.strokeRect(x - 1, y - 1, cw + 2, ch + 2);
      ctx.drawImage(portraitCanvas, x, y, cw, ch);
    }
  }
  showResult(canvas.toDataURL('image/jpeg', 0.95), `passport_${layout}.jpg`, false, { originalUrl: dataUrl, meta: '1200×1800 px' });
}

async function processAadhaar() {
  const f1 = document.getElementById('aadhFront').files[0], f2 = document.getElementById('aadhBack').files[0];
  if (!f1 || !f2) return alert('Select both front and back images.');
  const layout = document.getElementById('aadhLayout').value;
  const [{ img: img1 }, { img: img2 }] = await Promise.all([loadImage(f1), loadImage(f2)]);
  const canvas = document.createElement('canvas'), ctx = canvas.getContext('2d');
  if (layout === 'vertical') {
    const h1 = (img1.height / img1.width) * 900, h2 = (img2.height / img2.width) * 900;
    canvas.width = 960; canvas.height = h1 + h2 + 80;
    ctx.fillStyle = '#FFF'; ctx.fillRect(0, 0, canvas.width, canvas.height);
    ctx.drawImage(img1, 30, 30, 900, h1); ctx.drawImage(img2, 30, h1 + 50, 900, h2);
  } else {
    const w1 = (img1.width / img1.height) * 600, w2 = (img2.width / img2.height) * 600;
    canvas.width = w1 + w2 + 80; canvas.height = 660;
    ctx.fillStyle = '#FFF'; ctx.fillRect(0, 0, canvas.width, canvas.height);
    ctx.drawImage(img1, 30, 30, w1, 600); ctx.drawImage(img2, w1 + 50, 30, w2, 600);
  }
  showResult(canvas.toDataURL('image/jpeg', 0.92), 'merged_id.jpg');
}

async function processDOP() {
  const file = document.getElementById('dopFile').files[0];
  if (!file) return alert('Select photo.');
  const name = document.getElementById('dopName').value.trim().toUpperCase() || 'APPLICANT NAME';
  const dop = document.getElementById('dopDate').value;
  const { img, dataUrl } = await loadImage(file);
  const canvas = document.createElement('canvas'), ctx = canvas.getContext('2d');
  canvas.width = img.width; canvas.height = img.height;
  ctx.drawImage(img, 0, 0);
  const bH = Math.max(55, canvas.height * 0.18);
  ctx.fillStyle = '#FFF'; ctx.fillRect(0, canvas.height - bH, canvas.width, bH);
  ctx.fillStyle = '#000'; ctx.textAlign = 'center';
  const fSize = Math.max(14, bH * 0.32);
  ctx.font = `bold ${fSize}px sans-serif`;
  ctx.fillText(name, canvas.width / 2, canvas.height - bH + fSize * 1.2);
  ctx.font = `${fSize * 0.85}px sans-serif`;
  ctx.fillText(`DOP: ${dop}`, canvas.width / 2, canvas.height - fSize * 0.5);
  showResult(canvas.toDataURL('image/jpeg', 0.95), 'stamped_photo.jpg', false, { originalUrl: dataUrl });
}

async function processSigClean() {
  const file = document.getElementById('sigFile').files[0];
  if (!file) return alert('Select signature.');
  const th = parseInt(document.getElementById('sigThreshold').value, 10);
  const transparent = document.getElementById('sigTrans').checked;
  const { img, dataUrl } = await loadImage(file);
  const canvas = document.createElement('canvas'), ctx = canvas.getContext('2d');
  canvas.width = img.width; canvas.height = img.height;
  ctx.fillStyle = '#FFF'; ctx.fillRect(0, 0, canvas.width, canvas.height);
  ctx.drawImage(img, 0, 0);
  const d = ctx.getImageData(0, 0, canvas.width, canvas.height);
  for (let i = 0; i < d.data.length; i += 4) {
    const isInk = (0.299 * d.data[i] + 0.587 * d.data[i + 1] + 0.114 * d.data[i + 2]) < th;
    if (isInk) { d.data[i] = d.data[i + 1] = d.data[i + 2] = 0; d.data[i + 3] = 255; }
    else { d.data[i] = d.data[i + 1] = d.data[i + 2] = 255; d.data[i + 3] = transparent ? 0 : 255; }
  }
  ctx.putImageData(d, 0, 0);
  const mime = transparent ? 'image/png' : 'image/jpeg';
  showResult(canvas.toDataURL(mime, 0.95), transparent ? 'clean_sig.png' : 'clean_sig.jpg', false, { originalUrl: dataUrl, transparent });
}

async function processCompressKB() {
  const file = document.getElementById('compFile').files[0];
  const targetKB = parseInt(document.getElementById('compTarget').value, 10);
  if (!file || !targetKB) return alert('Select image and target KB.');
  const { img, dataUrl } = await loadImage(file);
  let w = img.width, h = img.height, q = 0.9;
  const canvas = document.createElement('canvas'), ctx = canvas.getContext('2d');
  canvas.width = w; canvas.height = h;
  ctx.fillStyle = '#FFF'; ctx.fillRect(0, 0, w, h);
  ctx.drawImage(img, 0, 0);
  const toBlob = (qual) => new Promise(r => canvas.toBlob(r, 'image/jpeg', qual));
  let blob = await toBlob(q);
  while (blob.size / 1024 > targetKB) {
    if (q > 0.15) q = Math.max(0.15, q - 0.1);
    else {
      w = Math.floor(w * 0.85); h = Math.floor(h * 0.85);
      if (w < 100 || h < 100) break;
      canvas.width = w; canvas.height = h;
      ctx.fillStyle = '#FFF'; ctx.fillRect(0, 0, w, h);
      ctx.drawImage(img, 0, 0, w, h); q = 0.5;
    }
    blob = await toBlob(q);
  }
  showResult(URL.createObjectURL(blob), `compressed_${targetKB}kb.jpg`, false, { originalUrl: dataUrl, meta: `${(blob.size / 1024).toFixed(1)} KB` });
}

async function processExactResize() {
  const file = document.getElementById('resFile').files[0];
  const w = parseInt(document.getElementById('resW').value, 10), h = parseInt(document.getElementById('resH').value, 10);
  if (!file || !w || !h) return alert('Provide valid dimensions.');
  const { img, dataUrl } = await loadImage(file);
  const canvas = document.createElement('canvas');
  canvas.width = w; canvas.height = h;
  const ctx = canvas.getContext('2d');
  ctx.fillStyle = '#FFF'; ctx.fillRect(0, 0, w, h);
  ctx.drawImage(img, 0, 0, w, h);
  showResult(canvas.toDataURL('image/jpeg', 0.95), `resized_${w}x${h}.jpg`, false, { originalUrl: dataUrl, meta: `${w}×${h} px` });
}

async function processCrop() {
  const file = document.getElementById('cropFile').files[0], ratio = document.getElementById('cropRatio').value;
  if (!file) return alert('Select image.');
  const { img, dataUrl } = await loadImage(file);
  const [rw, rh] = ratio.split(':').map(Number);
  let tw = img.width, th = (img.width * rh) / rw;
  if (th > img.height) { th = img.height; tw = (img.height * rw) / rh; }
  const canvas = document.createElement('canvas');
  canvas.width = Math.round(tw); canvas.height = Math.round(th);
  canvas.getContext('2d').drawImage(img, (img.width - tw) / 2, (img.height - th) / 2, tw, th, 0, 0, canvas.width, canvas.height);
  showResult(canvas.toDataURL('image/jpeg', 0.95), 'cropped.jpg', false, { originalUrl: dataUrl, meta: `${canvas.width}×${canvas.height} px` });
}

async function processRotate() {
  const file = document.getElementById('rotFile').files[0], val = document.getElementById('rotAngle').value;
  if (!file) return alert('Select image.');
  const { img, dataUrl } = await loadImage(file);
  const canvas = document.createElement('canvas'), ctx = canvas.getContext('2d');
  if (val === 'flipH' || val === 'flipV') {
    canvas.width = img.width; canvas.height = img.height;
    ctx.translate(val === 'flipH' ? canvas.width : 0, val === 'flipV' ? canvas.height : 0);
    ctx.scale(val === 'flipH' ? -1 : 1, val === 'flipV' ? -1 : 1);
    ctx.drawImage(img, 0, 0);
  } else {
    const deg = parseInt(val, 10);
    canvas.width = (deg === 90 || deg === 270) ? img.height : img.width;
    canvas.height = (deg === 90 || deg === 270) ? img.width : img.height;
    ctx.translate(canvas.width / 2, canvas.height / 2);
    ctx.rotate(deg * Math.PI / 180);
    ctx.drawImage(img, -img.width / 2, -img.height / 2);
  }
  showResult(canvas.toDataURL('image/jpeg', 0.95), 'rotated.jpg', false, { originalUrl: dataUrl });
}

async function processEnhance() {
  const file = document.getElementById('enhFile').files[0];
  if (!file) return alert('Select photo.');
  const b = document.getElementById('enhBright').value;
  const ct = document.getElementById('enhContrast').value;
  const s = document.getElementById('enhSat').value;
  const { img, dataUrl } = await loadImage(file);
  const canvas = document.createElement('canvas'), ctx = canvas.getContext('2d');
  canvas.width = img.width; canvas.height = img.height;
  ctx.filter = `brightness(${b}%) contrast(${ct}%) saturate(${s}%)`;
  ctx.drawImage(img, 0, 0);
  showResult(canvas.toDataURL('image/jpeg', 0.95), 'enhanced.jpg', false, { originalUrl: dataUrl });
}

async function processDocScan() {
  const file = document.getElementById('scanFile').files[0];
  if (!file) return alert('Select document photo.');
  const mode = document.getElementById('scanMode').value;
  const { img, dataUrl } = await loadImage(file);
  const canvas = document.createElement('canvas'), ctx = canvas.getContext('2d');
  canvas.width = img.width; canvas.height = img.height;
  ctx.filter = mode === 'color' ? 'contrast(145%) saturate(120%)' : 'grayscale(100%) contrast(155%) brightness(110%)';
  ctx.drawImage(img, 0, 0);
  if (mode === 'bw') {
    const d = ctx.getImageData(0, 0, canvas.width, canvas.height);
    for (let i = 0; i < d.data.length; i += 4) {
      const v = d.data[i] > 160 ? 255 : d.data[i] < 90 ? 12 : d.data[i];
      d.data[i] = d.data[i + 1] = d.data[i + 2] = v;
    }
    ctx.putImageData(d, 0, 0);
  }
  showResult(canvas.toDataURL('image/jpeg', 0.95), 'scanned_document.jpg', false, { originalUrl: dataUrl });
}

async function processWatermark() {
  const file = document.getElementById('wmFile').files[0];
  if (!file) return alert('Select image.');
  const text = document.getElementById('wmText').value.trim() || 'CONFIDENTIAL';
  const place = document.getElementById('wmPlace').value;
  const color = document.getElementById('wmColor').value;
  const alpha = parseInt(document.getElementById('wmAlpha').value, 10) / 100;
  const { img, dataUrl } = await loadImage(file);
  const canvas = document.createElement('canvas'), ctx = canvas.getContext('2d');
  canvas.width = img.width; canvas.height = img.height;
  ctx.drawImage(img, 0, 0);
  ctx.fillStyle = color;
  ctx.globalAlpha = alpha;
  const base = Math.min(canvas.width, canvas.height);
  if (place === 'corner') {
    ctx.font = `bold ${Math.max(18, base * 0.05)}px sans-serif`;
    ctx.textAlign = 'right';
    ctx.fillText(text, canvas.width - 24, canvas.height - 24);
  } else if (place === 'center') {
    ctx.font = `bold ${Math.max(24, base * 0.075)}px sans-serif`;
    ctx.textAlign = 'center';
    ctx.translate(canvas.width / 2, canvas.height / 2);
    ctx.rotate(-0.48);
    ctx.fillText(text, 0, 0);
  } else {
    ctx.font = `bold ${Math.max(20, base * 0.055)}px sans-serif`;
    ctx.textAlign = 'center';
    ctx.translate(canvas.width / 2, canvas.height / 2);
    ctx.rotate(-0.52);
    const diag = Math.max(canvas.width, canvas.height);
    const stepX = Math.max(ctx.measureText(text).width + base * 0.2, base * 0.45);
    const stepY = base * 0.3;
    for (let y = -diag; y < diag; y += stepY) {
      for (let x = -diag; x < diag; x += stepX) ctx.fillText(text, x, y);
    }
  }
  showResult(canvas.toDataURL('image/jpeg', 0.95), 'watermarked.jpg', false, { originalUrl: dataUrl });
}

async function processFormat() {
  const file = document.getElementById('fmtFile').files[0], format = document.getElementById('fmtTarget').value;
  if (!file) return alert('Select image.');
  const { img, dataUrl } = await loadImage(file);
  const canvas = document.createElement('canvas');
  canvas.width = img.width; canvas.height = img.height;
  const ctx = canvas.getContext('2d');
  if (format === 'image/jpeg') { ctx.fillStyle = '#FFF'; ctx.fillRect(0, 0, canvas.width, canvas.height); }
  ctx.drawImage(img, 0, 0);
  const ext = format === 'image/jpeg' ? 'jpg' : format.split('/')[1];
  showResult(canvas.toDataURL(format, 0.95), `converted.${ext}`, false, {
    originalUrl: dataUrl,
    transparent: format !== 'image/jpeg'
  });
}

function patchJpegDpiBytes(bytes, dpi) {
  if (bytes.length < 20 || bytes[0] !== 0xFF || bytes[1] !== 0xD8) return bytes;
  const hi = (dpi >> 8) & 0xFF;
  const lo = dpi & 0xFF;
  if (bytes[2] === 0xFF && bytes[3] === 0xE0 &&
      bytes[6] === 0x4A && bytes[7] === 0x46 && bytes[8] === 0x49 && bytes[9] === 0x46 && bytes[10] === 0x00) {
    const out = new Uint8Array(bytes);
    out[13] = 0x01; out[14] = hi; out[15] = lo; out[16] = hi; out[17] = lo;
    return out;
  }
  const jfif = new Uint8Array([0xFF, 0xE0, 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01, 0x01, 0x01, hi, lo, hi, lo, 0x00, 0x00]);
  const out = new Uint8Array(bytes.length + jfif.length);
  out.set(bytes.subarray(0, 2), 0);
  out.set(jfif, 2);
  out.set(bytes.subarray(2), 2 + jfif.length);
  return out;
}

async function processDPI() {
  const file = document.getElementById('dpiFile').files[0];
  const dpi = parseInt(document.getElementById('dpiVal').value, 10);
  if (!file) return alert('Select image.');
  const { img, dataUrl } = await loadImage(file);
  const canvas = document.createElement('canvas');
  canvas.width = img.width; canvas.height = img.height;
  const ctx = canvas.getContext('2d');
  ctx.fillStyle = '#FFF'; ctx.fillRect(0, 0, canvas.width, canvas.height);
  ctx.drawImage(img, 0, 0);
  const blob = await new Promise(r => canvas.toBlob(r, 'image/jpeg', 0.95));
  const patched = patchJpegDpiBytes(new Uint8Array(await blob.arrayBuffer()), dpi);
  const outUrl = URL.createObjectURL(new Blob([patched], { type: 'image/jpeg' }));
  showResult(outUrl, `image_${dpi}dpi.jpg`, false, { originalUrl: dataUrl, meta: `${dpi} DPI JFIF` });
}

async function processPDFCompress() {
  const file = document.getElementById('pdfCompFile').files[0];
  if (!file) return alert('Select a PDF file.');
  const compLevel = document.querySelector('input[name="compLevel"]:checked').value;
  let scale = 1.5, quality = 0.6;
  if (compLevel === 'max') { scale = 1.0; quality = 0.4; }
  if (compLevel === 'hq') { scale = 2.0; quality = 0.8; }
  const arrayBuffer = await readFileAsArrayBuffer(file);
  const pdfjsLib = window['pdfjs-dist/build/pdf'];
  pdfjsLib.GlobalWorkerOptions.workerSrc = 'https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.worker.min.js';
  const pdf = await pdfjsLib.getDocument({ data: arrayBuffer }).promise;
  const newPdf = await PDFLib.PDFDocument.create();
  for (let p = 1; p <= pdf.numPages; p++) {
    const page = await pdf.getPage(p);
    const vp = page.getViewport({ scale });
    const canvas = document.createElement('canvas');
    canvas.width = vp.width; canvas.height = vp.height;
    await page.render({ canvasContext: canvas.getContext('2d'), viewport: vp }).promise;
    const imgBytes = await fetch(canvas.toDataURL('image/jpeg', quality)).then(r => r.arrayBuffer());
    const pdfImg = await newPdf.embedJpg(imgBytes);
    const pdfPage = newPdf.addPage([vp.width, vp.height]);
    pdfPage.drawImage(pdfImg, { x: 0, y: 0, width: vp.width, height: vp.height });
  }
  const pdfBytes = await newPdf.save();
  showResult(URL.createObjectURL(new Blob([pdfBytes], { type: 'application/pdf' })), `compressed_${compLevel}.pdf`, true);
}

async function processPDFMerge() {
  const files = document.getElementById('pdfMergeFiles').files;
  if (files.length < 2) return alert('Select 2+ PDF files.');
  const merged = await PDFLib.PDFDocument.create();
  for (const f of files) {
    const doc = await PDFLib.PDFDocument.load(await readFileAsArrayBuffer(f));
    (await merged.copyPages(doc, doc.getPageIndices())).forEach(p => merged.addPage(p));
  }
  showResult(URL.createObjectURL(new Blob([await merged.save()], { type: 'application/pdf' })), 'merged.pdf', true);
}

async function processPDFSplit() {
  const file = document.getElementById('pdfSplitFile').files[0];
  const start = parseInt(document.getElementById('splitStart').value, 10);
  const end = parseInt(document.getElementById('splitEnd').value, 10);
  if (!file) return alert('Select PDF.');
  const src = await PDFLib.PDFDocument.load(await readFileAsArrayBuffer(file));
  if (start < 1 || end > src.getPageCount() || start > end) return alert(`Invalid range (1–${src.getPageCount()}).`);
  const out = await PDFLib.PDFDocument.create();
  const idx = Array.from({ length: end - start + 1 }, (_, i) => start - 1 + i);
  (await out.copyPages(src, idx)).forEach(p => out.addPage(p));
  showResult(URL.createObjectURL(new Blob([await out.save()], { type: 'application/pdf' })), 'split.pdf', true);
}

async function processImagesToPDF() {
  const files = document.getElementById('imgPdfFiles').files;
  if (!files.length) return alert('Select at least one image.');
  const doc = await PDFLib.PDFDocument.create();
  for (const f of files) {
    const buf = await readFileAsArrayBuffer(f);
    const img = f.type === 'image/png' ? await doc.embedPng(buf) : await doc.embedJpg(buf);
    const page = doc.addPage([595.28, 841.89]);
    const { width, height } = img.scaleToFit(555.28, 801.89);
    page.drawImage(img, { x: 20 + (555.28 - width) / 2, y: 20 + (801.89 - height) / 2, width, height });
  }
  showResult(URL.createObjectURL(new Blob([await doc.save()], { type: 'application/pdf' })), 'images_to_pdf.pdf', true);
}

async function processPDFToImage() {
  const file = document.getElementById('pdfImgFile').files[0];
  const pageNum = parseInt(document.getElementById('pdfImgPage').value, 10);
  const fmt = document.getElementById('pdfImgFmt').value;
  if (!file) return alert('Select PDF.');
  const pdfjsLib = window['pdfjs-dist/build/pdf'];
  pdfjsLib.GlobalWorkerOptions.workerSrc = 'https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.worker.min.js';
  const pdf = await pdfjsLib.getDocument({ data: await readFileAsArrayBuffer(file) }).promise;
  if (pageNum < 1 || pageNum > pdf.numPages) return alert(`Invalid page (1–${pdf.numPages}).`);
  const page = await pdf.getPage(pageNum);
  const vp = page.getViewport({ scale: 2.5 });
  const canvas = document.createElement('canvas');
  canvas.width = vp.width; canvas.height = vp.height;
  await page.render({ canvasContext: canvas.getContext('2d'), viewport: vp }).promise;
  const ext = fmt === 'image/png' ? 'png' : 'jpg';
  showResult(canvas.toDataURL(fmt, 0.95), `pdf_page_${pageNum}.${ext}`);
}

async function processPDFRotate() {
  const file = document.getElementById('pdfRotFile').files[0];
  const deg = parseInt(document.getElementById('pdfRotAngle').value, 10);
  if (!file) return alert('Select PDF.');
  const doc = await PDFLib.PDFDocument.load(await readFileAsArrayBuffer(file));
  doc.getPages().forEach(p => p.setRotation(PDFLib.degrees(p.getRotation().angle + deg)));
  showResult(URL.createObjectURL(new Blob([await doc.save()], { type: 'application/pdf' })), 'rotated.pdf', true);
}

async function processPDFRemove() {
  const file = document.getElementById('pdfRemoveFile').files[0];
  const pageNum = parseInt(document.getElementById('pdfRemovePage').value, 10);
  if (!file) return alert('Select PDF.');
  const doc = await PDFLib.PDFDocument.load(await readFileAsArrayBuffer(file));
  if (doc.getPageCount() <= 1) return alert('Cannot remove the only page of a 1-page PDF.');
  if (pageNum < 1 || pageNum > doc.getPageCount()) return alert(`Invalid page number (1–${doc.getPageCount()}).`);
  doc.removePage(pageNum - 1);
  showResult(URL.createObjectURL(new Blob([await doc.save()], { type: 'application/pdf' })), 'page_removed.pdf', true);
}

renderDashboard();
