// TAPAK website — menu mobile + tahun footer + animasi masuk saat di-scroll
// + info rilis terbaru dari GitHub (otomatis, fallback statis bila offline).
(function () {
  var btn = document.getElementById('menuBtn');
  var links = document.getElementById('navLinks');
  if (btn && links) {
    btn.addEventListener('click', function () {
      var open = links.classList.toggle('open');
      btn.setAttribute('aria-expanded', open ? 'true' : 'false');
    });
    links.addEventListener('click', function (e) {
      if (e.target.tagName === 'A') {
        links.classList.remove('open');
        btn.setAttribute('aria-expanded', 'false');
      }
    });
  }
  var y = document.getElementById('year');
  if (y) y.textContent = new Date().getFullYear();

  // v2.1.0: elemen .reveal muncul halus saat masuk viewport.
  var revealEls = document.querySelectorAll('.reveal');
  if ('IntersectionObserver' in window && revealEls.length) {
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          entry.target.classList.add('visible');
          io.unobserve(entry.target);
        }
      });
    }, { threshold: 0.12 });
    revealEls.forEach(function (el) { io.observe(el); });
  } else {
    revealEls.forEach(function (el) { el.classList.add('visible'); });
  }

  // v2.1.0: versi + tombol unduh mengikuti rilis terbaru di GitHub.
  // Satu sumber kebenaran: https://api.github.com/repos/Hklrky/tapak/releases/latest
  // Bila API gagal/offline, tampilkan fallback statis (bukan angka kosong).
  var info = document.getElementById('releaseInfo');
  var dlBtn = document.getElementById('downloadLatest');
  function fallback() {
    if (info) {
      info.innerHTML = 'Rilis stabil tersedia di GitHub — <span class="dim">tidak bisa memeriksa versi terbaru saat ini (offline/API gagal).</span>';
    }
  }
  if (!info) return;
  fetch('https://api.github.com/repos/Hklrky/tapak/releases/latest')
    .then(function (r) { if (!r.ok) throw new Error('HTTP ' + r.status); return r.json(); })
    .then(function (rel) {
      var tag = rel.tag_name || '';
      var version = tag.replace(/^v/, '') || 'terbaru';
      var date = rel.published_at
        ? new Date(rel.published_at).toLocaleDateString('id-ID', { day: 'numeric', month: 'long', year: 'numeric' })
        : '';
      var apk = null;
      (rel.assets || []).forEach(function (a) {
        if (a && /\.apk$/i.test(a.name || '')) apk = a.browser_download_url;
      });
      info.innerHTML = 'Versi terbaru: <strong>' + version + '</strong>'
        + (date ? ' <span class="dim">• dirilis ' + date + '</span>' : '');
      if (apk && dlBtn) {
        dlBtn.href = apk;
        dlBtn.textContent = '⬇ Unduh APK v' + version;
      }
    })
    .catch(fallback);
})();
