// Wait for the illustration to be in view. Scrolling back never replays the cue.
(() => {
  const art = document.querySelector('.art');
  const reduce = matchMedia('(prefers-reduced-motion: reduce)');
  if (!art || !('IntersectionObserver' in window)) return;
  const firstView = new IntersectionObserver(([entry]) => {
    if (entry.isIntersecting && entry.intersectionRatio >= .35) start();
  }, { threshold: .35 });

  function start() {
    firstView.disconnect();
    if (!reduce.matches && !document.hidden) art.classList.add('motion');
  }
  function stop() {
    firstView.disconnect();
    art.classList.remove('motion');
  }
  art.closest('fieldset').addEventListener('change', start);
  document.addEventListener('visibilitychange', () => { if (document.hidden) stop(); });
  reduce.addEventListener('change', stop);
  if (!reduce.matches && !document.hidden) firstView.observe(art);
})();
