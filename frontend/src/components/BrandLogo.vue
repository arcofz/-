<template>
  <span class="brand-logo" :class="`size-${size}`">
    <svg class="brand-mark" viewBox="0 0 56 56" aria-hidden="true">
      <circle cx="28" cy="28" r="27" class="mark-bg" />
      <circle cx="28" cy="28" r="16" class="mark-ring" />
      <circle cx="28" cy="28" r="9.5" class="mark-ring soft" />
      <path d="M28 28 L43 17" class="mark-sweep" />
      <circle cx="28" cy="28" r="3" class="mark-dot" />
      <circle cx="38.5" cy="20" r="2.2" class="mark-dot" />
    </svg>
    <span class="brand-text">
      <strong>寻物雷达</strong>
      <em v-if="tagline">CAMPUS LOST &amp; FOUND</em>
    </span>
  </span>
</template>

<script setup>
defineProps({
  size: { type: String, default: 'sm' },
  tagline: { type: Boolean, default: false }
})
</script>

<style scoped>
.brand-logo {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: var(--ink);
  line-height: 1;
}

.brand-mark {
  display: block;
  flex-shrink: 0;
}

.mark-bg {
  fill: var(--accent);
}

.mark-ring {
  fill: none;
  stroke: rgba(255, 255, 255, 0.42);
  stroke-width: 1.3;
}

.mark-ring.soft {
  stroke: rgba(255, 255, 255, 0.26);
}

.mark-sweep {
  stroke: rgba(255, 255, 255, 0.9);
  stroke-width: 1.8;
  stroke-linecap: round;
}

.mark-dot {
  fill: #fff;
}

.brand-text {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.brand-text strong {
  font-family: "Songti SC", "STSong", "SimSun", "Noto Serif SC", serif;
  color: var(--ink);
  letter-spacing: 0.05em;
  font-weight: 700;
}

.brand-text em {
  font-style: normal;
  color: var(--gold);
  font-size: 9px;
  letter-spacing: 0.18em;
  font-weight: 600;
}

.size-sm .brand-mark {
  width: 32px;
  height: 32px;
}

.size-sm .brand-text strong {
  font-size: 19px;
}

.size-lg .brand-mark {
  width: 56px;
  height: 56px;
}

.size-lg .brand-text strong {
  font-size: 34px;
}

.size-lg .brand-text em {
  font-size: 10.5px;
  letter-spacing: 0.2em;
  margin-top: 2px;
}
</style>
