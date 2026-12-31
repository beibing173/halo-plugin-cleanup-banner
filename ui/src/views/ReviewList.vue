<script setup lang="ts">
import { computed, onMounted, ref } from "vue";

interface ReviewItem {
  name: string;
  title: string;
  slug: string;
  permalink: string;
  level: string;
  flags: string[];
  labels: string[];
  note: string;
  lastModifyTime: string;
}

interface ReviewSummary {
  matched: number;
  flagCounts: Record<string, number>;
  levelCounts: Record<string, number>;
  flagLabels: Record<string, string>;
}

interface ReviewResult {
  total: number;
  returned: number;
  items: ReviewItem[];
  summary: ReviewSummary;
}

const API = "/apis/console.api.cleanup.zzrbk.xyz/v1alpha1/reviews";
const LEVELS: Record<string, string> = {
  draft: "草稿",
  wip: "待整理",
  reviewed: "基本完成",
};

const loading = ref(false);
const error = ref("");
const result = ref<ReviewResult | null>(null);
const flag = ref("");
const level = ref("");

const flagOptions = computed(() => {
  const counts = result.value?.summary.flagCounts ?? {};
  const labels = result.value?.summary.flagLabels ?? {};
  return Object.keys(counts).map((key) => ({
    value: key,
    label: `${labels[key] ?? key} (${counts[key]})`,
  }));
});

const items = computed(() => result.value?.items ?? []);
const summary = computed(() => result.value?.summary ?? null);

async function load() {
  loading.value = true;
  error.value = "";
  try {
    const params = new URLSearchParams({ size: "100" });
    if (flag.value) params.set("flag", flag.value);
    if (level.value) params.set("level", level.value);
    const response = await fetch(`${API}?${params.toString()}`, {
      credentials: "same-origin",
      headers: { Accept: "application/json" },
    });
    if (!response.ok) {
      throw new Error(`请求失败（HTTP ${response.status}）`);
    }
    result.value = (await response.json()) as ReviewResult;
  } catch (e) {
    error.value = e instanceof Error ? e.message : "加载失败";
    result.value = null;
  } finally {
    loading.value = false;
  }
}

function formatDate(value: string) {
  if (!value) return "-";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "-" : date.toLocaleDateString();
}

function excerpt(value: string) {
  return value.length > 120 ? `${value.slice(0, 120)}…` : value;
}

onMounted(load);
</script>

<template>
  <div class="cb-page">
    <header class="cb-head">
      <div>
        <h2 class="cb-title">待完善文章</h2>
        <p class="cb-desc">
          汇总所有已发布且带自评标注的文章。标注在文章编辑页「设置 → 元数据」中填写。
        </p>
      </div>
      <button class="cb-btn" type="button" :disabled="loading" @click="load">
        {{ loading ? "加载中…" : "刷新" }}
      </button>
    </header>

    <section v-if="summary" class="cb-stats">
      <div class="cb-stat">
        <span class="cb-stat-value">{{ result?.total ?? 0 }}</span>
        <span class="cb-stat-label">匹配文章</span>
      </div>
      <div v-for="(count, key) in summary.levelCounts" :key="key" class="cb-stat">
        <span class="cb-stat-value">{{ count }}</span>
        <span class="cb-stat-label">{{ LEVELS[key] ?? key }}</span>
      </div>
      <div v-for="(count, key) in summary.flagCounts" :key="key" class="cb-stat">
        <span class="cb-stat-value">{{ count }}</span>
        <span class="cb-stat-label">{{ summary.flagLabels[key] ?? key }}</span>
      </div>
    </section>

    <section class="cb-filters">
      <label class="cb-field">
        <span>标注项</span>
        <select v-model="flag" @change="load">
          <option value="">全部</option>
          <option v-for="option in flagOptions" :key="option.value" :value="option.value">
            {{ option.label }}
          </option>
        </select>
      </label>
      <label class="cb-field">
        <span>完善程度</span>
        <select v-model="level" @change="load">
          <option value="">全部</option>
          <option value="draft">草稿</option>
          <option value="wip">待整理</option>
          <option value="reviewed">基本完成</option>
        </select>
      </label>
      <span class="cb-hint">筛选与统计基于文章的标注数据，不修改正文内容。</span>
    </section>

    <p v-if="error" class="cb-error" role="alert">加载失败：{{ error }}，请刷新重试。</p>
    <p v-else-if="loading" class="cb-placeholder">正在加载…</p>
    <p v-else-if="items.length === 0" class="cb-placeholder">
      暂无符合条件的文章。请先在文章编辑页「设置 → 元数据」中勾选自评项。
    </p>
    <div v-else class="cb-list">
      <article v-for="item in items" :key="item.name" class="cb-row">
        <div class="cb-row-main">
          <div class="cb-row-head">
            <a v-if="item.permalink" class="cb-row-title" :href="item.permalink" target="_blank" rel="noopener">
              {{ item.title || item.slug || item.name }}
            </a>
            <span v-else class="cb-row-title">{{ item.title || item.slug || item.name }}</span>
            <span v-if="LEVELS[item.level]" class="cb-badge" :class="`cb-level-${item.level}`">
              {{ LEVELS[item.level] }}
            </span>
          </div>
          <div class="cb-tags">
            <span v-for="(label, index) in item.labels" :key="index" class="cb-tag">{{ label }}</span>
            <span v-if="item.labels.length === 0" class="cb-muted">仅作者说明或完善程度</span>
          </div>
          <p v-if="item.note" class="cb-note">{{ excerpt(item.note) }}</p>
        </div>
        <div class="cb-row-side">
          <span class="cb-muted">{{ formatDate(item.lastModifyTime) }}</span>
          <a class="cb-link" :href="`/console/posts/editor?name=${encodeURIComponent(item.name)}`">
            编辑文章
          </a>
        </div>
      </article>
    </div>

    <p v-if="result && result.total > result.returned" class="cb-hint">
      共 {{ result.total }} 篇，当前显示 {{ result.returned }} 篇（单次上限 100）。
    </p>
  </div>
</template>

<style scoped>
.cb-page {
  padding: 4px 2px 24px;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC", "Microsoft YaHei", sans-serif;
  color: #1f2328;
  font-size: 13px;
  line-height: 1.6;
}
.cb-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}
.cb-title { margin: 0 0 4px; font-size: 16px; font-weight: 600; }
.cb-desc { margin: 0; color: #667085; font-size: 12.5px; }
.cb-btn {
  flex: none;
  padding: 6px 14px;
  border: 1px solid #d0d5dd;
  border-radius: 6px;
  background: #fff;
  color: #344054;
  font-size: 13px;
  cursor: pointer;
}
.cb-btn:hover:not(:disabled) { background: #f9fafb; }
.cb-btn:disabled { opacity: 0.6; cursor: not-allowed; }
.cb-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}
.cb-stat {
  min-width: 92px;
  padding: 10px 14px;
  border: 1px solid #e4e7ec;
  border-radius: 8px;
  background: #fcfcfd;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.cb-stat-value { font-size: 19px; font-weight: 600; line-height: 1.3; }
.cb-stat-label { color: #667085; font-size: 12px; }
.cb-filters {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 12px;
  padding: 12px 14px;
  margin-bottom: 14px;
  border: 1px solid #e4e7ec;
  border-radius: 8px;
  background: #f9fafb;
}
.cb-field { display: flex; flex-direction: column; gap: 4px; font-size: 12px; color: #667085; }
.cb-field select {
  min-width: 150px;
  padding: 5px 8px;
  border: 1px solid #d0d5dd;
  border-radius: 6px;
  background: #fff;
  color: #1f2328;
  font-size: 13px;
}
.cb-hint { color: #98a2b3; font-size: 12px; }
.cb-error {
  padding: 10px 12px;
  border: 1px solid #fecdca;
  border-radius: 6px;
  background: #fef3f2;
  color: #b42318;
}
.cb-placeholder { padding: 28px 12px; text-align: center; color: #98a2b3; }
.cb-list { display: flex; flex-direction: column; gap: 8px; }
.cb-row {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 14px;
  border: 1px solid #e4e7ec;
  border-radius: 8px;
  background: #fff;
}
.cb-row-main { flex: 1; min-width: 0; }
.cb-row-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.cb-row-title { font-weight: 600; color: #101828; text-decoration: none; }
a.cb-row-title:hover, .cb-link:hover { text-decoration: underline; }
.cb-badge {
  padding: 1px 8px;
  border: 1px solid #dcb25e;
  border-radius: 10px;
  color: #8a6516;
  font-size: 12px;
}
.cb-level-draft { border-color: #f79009; color: #b54708; }
.cb-level-reviewed { border-color: #12b76a; color: #027a48; }
.cb-tags { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 6px; }
.cb-tag {
  padding: 1px 8px;
  border-radius: 4px;
  background: #f2f4f7;
  color: #475467;
  font-size: 12px;
}
.cb-note { margin: 6px 0 0; color: #475467; font-size: 12.5px; }
.cb-muted { color: #98a2b3; font-size: 12px; }
.cb-row-side { display: flex; flex-direction: column; align-items: flex-end; gap: 6px; flex: none; }
.cb-link { color: #1570ef; text-decoration: none; font-size: 12.5px; }
</style>
