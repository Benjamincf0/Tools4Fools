<template>
  <main class="page home">
    <!-- Hero -->
    <section class="hero">
      <div class="tape" aria-hidden="true"></div>
      <div class="hero-body">
        <h1 class="hero-title">Your Dream Hardware Store.</h1>
        <p class="hero-sub">Rent the tools for your next big project</p>
        <div class="hero-actions">
          <RouterLink class="button home-button cta-primary" :to="{ name: 'tools' }">Browse tools</RouterLink>
          <RouterLink class="button home-button cta-secondary" :to="{ name: 'workshops' }">Browse workshops</RouterLink>
        </div>
      </div>
    </section>

    <!-- Two paths -->
    <section class="paths">
      <article class="path path-tools">
        <h2>Tools to rent</h2>
        <p class="home-p">Browse tools available to rent by the day or the week.</p>
        <RouterLink class="button home-button" :to="{ name: 'tools' }">Browse tools</RouterLink>
      </article>
      <article class="path path-workshops">
        <h2>Workshops</h2>
        <p class="home-p">Browse workshops and manage your account.</p>
        <RouterLink class="button home-button" :to="{ name: 'workshops' }">Browse workshops</RouterLink>
      </article>
    </section>

    <!-- Reviews -->
    <section class="reviews" aria-labelledby="reviews-heading">
      <h2 id="reviews-heading">What customers say</h2>

      <div class="reviews-layout">
        <aside class="summary">
          <p class="summary-score">4.3</p>
          <p class="stars" aria-label="4.3 out of 5 stars">
            <span class="on">★</span><span class="on">★</span><span class="on">★</span><span class="on">★</span><span>★</span>
          </p>
          <p class="summary-count">4 reviews</p>

          <ul class="bars">
            <li><span class="bar-label">5★</span><span class="bar-track"><span class="bar-fill" style="width: 50%"></span></span><span class="bar-count">2</span></li>
            <li><span class="bar-label">4★</span><span class="bar-track"><span class="bar-fill" style="width: 25%"></span></span><span class="bar-count">1</span></li>
            <li><span class="bar-label">3★</span><span class="bar-track"><span class="bar-fill" style="width: 25%"></span></span><span class="bar-count">1</span></li>
            <li><span class="bar-label">2★</span><span class="bar-track"><span class="bar-fill" style="width: 0%"></span></span><span class="bar-count">0</span></li>
            <li><span class="bar-label">1★</span><span class="bar-track"><span class="bar-fill" style="width: 0%"></span></span><span class="bar-count">0</span></li>
          </ul>
        </aside>

        <div class="review-list">
          <article class="review">
            <header class="review-head">
              <p class="stars small" aria-label="5 out of 5 stars"><span class="on">★</span><span class="on">★</span><span class="on">★</span><span class="on">★</span><span class="on">★</span></p>
              <h3>This store literally changed my life</h3>
            </header>
            <p class="review-body">This is totally a real review.</p>
            <p class="review-meta">Marwan K. on Nov 18, 2026</p>
          </article>

          <article class="review">
            <header class="review-head">
              <p class="stars small" aria-label="5 out of 5 stars"><span class="on">★</span><span class="on">★</span><span class="on">★</span><span class="on">★</span><span class="on">★</span></p>
              <h3>The welding workshop was worth it</h3>
            </header>
            <p class="review-body">Small group, plenty of hands-on time. I left with a finished bracket and the confidence to start my own project.</p>
            <p class="review-meta">Marc-André T. on Nov 2, 2026</p>
          </article>

          <article class="review">
            <header class="review-head">
              <p class="stars small" aria-label="4 out of 5 stars"><span class="on">★</span><span class="on">★</span><span class="on">★</span><span class="on">★</span><span>★</span></p>
              <h3>Great tools, popular ones book fast</h3>
            </header>
            <p class="review-body">Everything I rented worked perfectly. The only catch is that the pressure washer is gone by Friday, so reserve early.</p>
            <p class="review-meta">Priya S. on Oct 21, 2026</p>
          </article>

          <article class="review">
            <header class="review-head">
              <p class="stars small" aria-label="3 out of 5 stars"><span class="on">★</span><span class="on">★</span><span class="on">★</span><span>★</span><span>★</span></p>
              <h3>Good workshop, a bit crowded</h3>
            </header>
            <p class="review-body">Instructor knew the material well. The room felt tight with a full class, but I still learned a lot.</p>
            <p class="review-meta">Luc B. on Oct 5, 2026</p>
          </article>
        </div>
      </div>
    </section>
  </main>
</template>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Barlow+Condensed:wght@600;800&family=Source+Sans+3:wght@400;600&display=swap');

.home {
  --yellow: #ffc400;
  --graphite: #23272b;
  --steel: #5d676f;
  --concrete: #ebe9e4;
  --blueprint: var(--color-primary-hover); /* same blue as the app header */
  --white: #ffffff;

  --display: 'Barlow Condensed', 'Arial Narrow', Impact, sans-serif;
  --text: 'Source Sans 3', system-ui, -apple-system, 'Segoe UI', sans-serif;

  font-family: var(--text);
  color: var(--graphite);
  display: flex;
  flex-direction: column;
  gap: 3rem;
}

.h1 {
  font-size: 1.35rem;
}

h1, h2, h3 { font-family: var(--display); margin: 0; line-height: 1.05; }

/* Hero: sticker shape (square corners, top-right corner cut like .status-badge) */
.hero {
  background-color: var(--graphite);
  background-image:
    linear-gradient(color-mix(in srgb, var(--white) 7%, transparent) 1px, transparent 1px),
    linear-gradient(90deg, color-mix(in srgb, var(--white) 7%, transparent) 1px, transparent 1px);
  background-size: 28px 28px;
  color: var(--white);
  overflow: hidden;
  clip-path: polygon(0 0, calc(100% - 2rem) 0, 100% 2rem, 100% 100%, 0 100%);
}
.tape {
  height: 34px;
  background-color: var(--yellow);
  background-image:
    repeating-linear-gradient(90deg, var(--graphite) 0 2px, transparent 2px 10px),
    repeating-linear-gradient(90deg, var(--graphite) 0 2px, transparent 2px 50px);
  background-size: 100% 10px, 100% 20px;
  background-repeat: repeat-x;
  background-position: bottom left, bottom left;
}
.hero-body { padding: 3rem 2rem 3.25rem; }
.hero-title { color: var(--white); font-size: clamp(3rem, 10vw, 6.5rem); font-weight: 800; letter-spacing: 0.01em; text-transform: uppercase; }
.hero-sub { font-size: 1.35rem; max-width: 34ch; margin: 1rem 0 2rem; color: #d5d9dc; }
.hero-actions { display: flex; flex-wrap: wrap; gap: 0.75rem; }

.button { font-family: var(--display); font-weight: 600; font-size: 1.15rem; letter-spacing: 0.03em; }
.cta-primary { background: var(--yellow); color: var(--graphite); border: 2px solid var(--yellow); }
.cta-primary:hover { background: #ffd54a; border-color: #ffd54a; }
.cta-secondary { background: var(--yellow); color: var(--graphite); border: 2px solid var(--yellow); }
.cta-secondary:hover { background: #ffd54a; border-color: #ffd54a; }
.button:focus-visible { outline: 3px solid var(--blueprint); outline-offset: 2px; }

/* Paths: same sticker shape, smaller cut */
.paths { display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 1.25rem; }
.path {
  padding: 1.75rem;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 0.75rem;
  clip-path: polygon(0 0, calc(100% - 1.25rem) 0, 100% 1.25rem, 100% 100%, 0 100%);
}
.path {
  position: relative;
  isolation: isolate;
  background: var(--blueprint);
  color: var(--white);
  --grid-line: color-mix(in srgb, var(--white) 18%, transparent);
}
/* Grid layer, masked so the panel fades from flat color (top left) into the grid (bottom right) */
.path::before {
  content: '';
  position: absolute;
  inset: 0;
  z-index: -1;
  pointer-events: none;
  background-image:
    linear-gradient(var(--grid-line) 1px, transparent 1px),
    linear-gradient(90deg, var(--grid-line) 1px, transparent 1px);
  background-size: 28px 28px;
  -webkit-mask-image: linear-gradient(to bottom right, transparent 15%, #000 100%);
  mask-image: linear-gradient(to bottom right, transparent 15%, #000 100%);
}
/* Photo layer: sits under the grid, uses the same fade, and is tinted blue so the text stays readable */
.path::after {
  content: '';
  position: absolute;
  inset: 0;
  z-index: -2;
  pointer-events: none;
  background-size: cover;
  background-position: center;
  -webkit-mask-image: linear-gradient(to bottom right, transparent 15%, #000 100%);
  mask-image: linear-gradient(to bottom right, transparent 15%, #000 100%);
}
.path-tools::after {
  background-image:
    linear-gradient(color-mix(in srgb, var(--blueprint) 0%, transparent), color-mix(in srgb, var(--blueprint) 50%, transparent)),
    url('../assets/home2.jpg');
}
.path-workshops::after {
  background-image:
    linear-gradient(color-mix(in srgb, var(--blueprint) 0%, transparent), color-mix(in srgb, var(--blueprint) 50%, transparent)),
    url('../assets/home1.jpg');
}
.path h2 { font-size: 2.2rem; font-weight: 800; color: var(--white); }
.path .button { background: var(--white); color: var(--blueprint); border: 2px solid var(--white); }
.home-p { margin: 0; font-size: 1.1rem; }

/* Reviews */
.reviews h2 { font-size: 2.6rem; font-weight: 800; margin-bottom: 1.5rem; }
.reviews-layout { display: grid; grid-template-columns: minmax(200px, 260px) 1fr; gap: 2rem; align-items: start; }

.summary {
  background-color: var(--white);
  background-image:
    linear-gradient(color-mix(in srgb, var(--graphite) 8%, transparent) 1px, transparent 1px),
    linear-gradient(90deg, color-mix(in srgb, var(--graphite) 8%, transparent) 1px, transparent 1px);
  background-size: 28px 28px;
  padding: 1.5rem;
  border-radius: 6px;
}
.summary-score { font-family: var(--display); font-weight: 800; font-size: 4.5rem; line-height: 1; margin: 0; }
.summary-count { margin: 0.25rem 0 1rem; color: var(--steel); }

.stars { margin: 0.25rem 0; font-size: 1.4rem; letter-spacing: 0.1em; color: #c5c3bd; }
.stars .on { color: #e5a800; }
.stars.small { font-size: 1.05rem; margin: 0 0 0.35rem; }

.bars { list-style: none; margin: 0; padding: 0; display: grid; gap: 0.4rem; }
.bars li { display: grid; grid-template-columns: 2rem 1fr 1.5rem; align-items: center; gap: 0.5rem; font-size: 0.95rem; }
.bar-track { background: #d3d0c9; height: 8px; border-radius: 4px; overflow: hidden; }
.bar-fill { display: block; height: 100%; background: var(--graphite); }
.bar-count { text-align: right; color: var(--steel); }

.review-list { display: grid; gap: 1rem; }
.review {
  background: var(--white);
  padding: 1rem 1.25rem;
  clip-path: polygon(0 0, calc(100% - 1rem) 0, 100% 1rem, 100% 100%, 0 100%);
}
.review h3 { font-size: 1.5rem; font-weight: 600; }
.review-body { margin: 0.5rem 0; line-height: 1.5; max-width: 65ch; }
.review-meta { margin: 0; font-size: 0.9rem; color: var(--steel); }

@media (max-width: 720px) {
  .reviews-layout { grid-template-columns: 1fr; }
  .hero-body { padding: 2rem 1.25rem 2.25rem; }
}
</style>
