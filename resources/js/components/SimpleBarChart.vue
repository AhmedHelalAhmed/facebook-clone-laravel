<template>
    <div class="sb-card-subtle p-4 md:p-5 space-y-3">
        <div class="flex flex-wrap items-center justify-between gap-2">
            <h3 class="text-sm font-extrabold text-slate-900 dark:text-white">{{ title }}</h3>
            <div class="flex flex-wrap items-center gap-3 text-xs font-bold">
                <span v-for="s in series" :key="s.key" class="flex items-center gap-1.5">
                    <span class="w-3 h-3 rounded-sm inline-block" :style="{ backgroundColor: s.color }"></span>
                    <span>{{ s.label }}</span>
                </span>
            </div>
        </div>

        <div class="w-full overflow-x-auto">
            <svg :viewBox="`0 0 ${width} ${height}`" class="w-full h-52">
                <!-- Grid Lines -->
                <line v-for="g in 4" :key="'grid-' + g"
                      :x1="40" :x2="width - 15"
                      :y1="20 + ((g - 1) * (height - 55)) / 3"
                      :y2="20 + ((g - 1) * (height - 55)) / 3"
                      stroke="#cbd5e1" stroke-dasharray="3 3" stroke-width="1" />

                <!-- Bars per Day -->
                <g v-for="(row, idx) in data" :key="row.date || idx">
                    <g v-for="(s, sIdx) in series" :key="s.key">
                        <rect
                            :x="barX(idx, sIdx)"
                            :y="barY(row[s.key] || 0)"
                            :width="singleBarWidth"
                            :height="barHeight(row[s.key] || 0)"
                            :fill="s.color"
                            rx="3" />
                        <text
                            v-if="(row[s.key] || 0) > 0"
                            :x="barX(idx, sIdx) + singleBarWidth / 2"
                            :y="barY(row[s.key] || 0) - 4"
                            text-anchor="middle"
                            font-size="9"
                            font-weight="bold"
                            fill="#475569">
                            {{ row[s.key] }}
                        </text>
                    </g>

                    <!-- X Label -->
                    <text
                        :x="groupCenterX(idx)"
                        :y="height - 12"
                        text-anchor="middle"
                        font-size="10"
                        font-weight="bold"
                        fill="#64748b">
                        {{ row.label || (row.date ? row.date.slice(5) : '') }}
                    </text>
                </g>
            </svg>
        </div>
    </div>
</template>

<script>
export default {
    name: 'SimpleBarChart',
    props: {
        title: { type: String, default: 'Activity (Last 7 Days)' },
        data: { type: Array, default: () => [] },
        series: {
            type: Array,
            default: () => [
                { key: 'posts', label: 'Posts', color: '#2563eb' },
            ],
        },
    },
    data() {
        return {
            width: 640,
            height: 200,
        };
    },
    computed: {
        maxVal() {
            let max = 1;
            this.data.forEach((r) => {
                this.series.forEach((s) => {
                    const v = Number(r[s.key] || 0);
                    if (v > max) max = v;
                });
            });
            return max;
        },
        groupWidth() {
            const n = Math.max(this.data.length, 1);
            return (this.width - 60) / n;
        },
        singleBarWidth() {
            const count = Math.max(this.series.length, 1);
            return Math.min(22, Math.max(8, (this.groupWidth - 18) / count));
        },
    },
    methods: {
        groupCenterX(idx) {
            return 45 + idx * this.groupWidth + this.groupWidth / 2;
        },
        barX(idx, sIdx) {
            const totalBarsWidth = this.series.length * this.singleBarWidth + (this.series.length - 1) * 3;
            const start = this.groupCenterX(idx) - totalBarsWidth / 2;
            return start + sIdx * (this.singleBarWidth + 3);
        },
        barHeight(val) {
            const chartH = this.height - 55;
            return Math.max(2, (Number(val) / this.maxVal) * chartH);
        },
        barY(val) {
            return (this.height - 35) - this.barHeight(val);
        },
    },
};
</script>
