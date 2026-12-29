(() => {
  const clocks = new Intl.DateTimeFormat("ru-RU", {
    timeZone: "Europe/Moscow", hour: "2-digit", minute: "2-digit", second: "2-digit",
  });
  const charts = new Map();
  const plotHeight = 156;
  const actualSeries = 4;
  const resize = new ResizeObserver(entries => {
    for (const { target, contentRect } of entries) {
      const chart = charts.get(target.closest("[data-metric]")?.dataset.metric);
      if (chart && contentRect.width) chart.setSize({ width: Math.floor(contentRect.width), height: plotHeight });
    }
  });

  function squarePoints(plot, series, first, last) {
    const path = new Path2D();
    const size = 4 * uPlot.pxRatio;
    for (let i = first; i <= last; i++) {
      const value = plot.data[series][i];
      if (value == null) continue;
      const x = plot.valToPos(plot.data[0][i], "x", true);
      const y = plot.valToPos(value, "y", true);
      path.rect(x - size / 2, y - size / 2, size, size);
    }
    return { fill: path };
  }

  function rangePattern() {
    const tile = document.createElement("canvas");
    const size = Math.round(8 * uPlot.pxRatio);
    tile.width = tile.height = size;
    const ctx = tile.getContext("2d");
    ctx.strokeStyle = "#bbb";
    ctx.lineWidth = uPlot.pxRatio;
    ctx.moveTo(0, size);
    ctx.lineTo(size, 0);
    ctx.stroke();
    return ctx.createPattern(tile, "repeat");
  }

  function makeChart(host, unit, data) {
    const tip = document.createElement("div");
    tip.className = "climate-tip";
    tip.hidden = true;
    const axis = {
      stroke: "#000", font: `11px ${getComputedStyle(host).fontFamily}`, ticks: { show: false },
    };
    const guide = { width: 0, points: { show: false } };
    const plot = new uPlot({
      width: host.clientWidth, height: plotHeight, padding: [12, 12, 0, 0],
      legend: { show: false },
      cursor: { y: false, drag: { x: false, y: false }, points: { size: (_, i) => i === actualSeries ? 8 : 0 } },
      axes: [
        { ...axis, size: 25, space: 68, grid: { show: false },
          values: (_, ticks) => ticks.map(t => clocks.format(t * 1000)) },
        { ...axis, size: 36, space: 32, grid: { stroke: "#ddd", width: 1 } },
      ],
      series: [
        {}, guide, { ...guide },
        { stroke: "#444", width: 1.5, dash: [5, 4], points: { show: false } },
        { stroke: "#000", width: 2, points: { show: true, paths: squarePoints, fill: "#000" } },
      ],
      bands: [{ series: [1, 2], fill: rangePattern() }],
      hooks: {
        setCursor: [chart => {
          const index = chart.cursor.idx;
          const value = chart.data[actualSeries][index];
          tip.hidden = value == null;
          if (!tip.hidden) {
            tip.textContent = clocks.format(chart.data[0][index] * 1000) + " · " + value + " " + unit;
          }
        }],
      },
    }, data, host);
    plot.root.append(tip);
    return plot;
  }

  function render() {
    const block = document.querySelector(".microclimate");
    const samples = JSON.parse(block.dataset.history);
    resize.disconnect();
    if (!samples.length) {
      charts.forEach(chart => chart.destroy());
      charts.clear();
      return;
    }
    // Keep the latest uninterrupted run so long outages do not compress new readings.
    const maxGap = Number(block.dataset.gap);
    const times = [];
    const rows = [];
    for (const sample of samples) {
      const seconds = Date.parse(sample.at) / 1000;
      if (seconds - times.at(-1) > maxGap) {
        times.length = 0;
        rows.length = 0;
      }
      times.push(seconds);
      rows.push(sample);
    }
    // Extend only the profile lines until a second reading arrives.
    if (times.length === 1) {
      times.unshift(times[0] - 10);
      rows.unshift(null);
    }
    for (const card of block.querySelectorAll("[data-metric]")) {
      const { metric, unit } = card.dataset;
      const host = card.querySelector(".climate-plot");
      const range = card.querySelector(".climate-key")?.dataset;
      const line = key => times.map(() => range ? Number(range[key]) : null);
      const data = [times, line("max"), line("min"), line("target"), rows.map(row => row?.[metric] ?? null)];
      const chart = charts.get(metric);
      if (chart) {
        host.append(chart.root);
        chart.setData(data);
      } else {
        charts.set(metric, makeChart(host, unit, data));
      }
      resize.observe(host);
    }
  }

  document.addEventListener("readingsupdated", render);
  render();
})();
