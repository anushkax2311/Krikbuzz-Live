// Usage: node ws-load.mjs   (Node 22+, no dependencies)
// Env: BASE_URL, CLIENTS, DURATION_S
const base = process.env.BASE_URL ?? 'http://localhost:8080';
const clients = Number(process.env.CLIENTS ?? 50);
const durationMs = Number(process.env.DURATION_S ?? 60) * 1000;

const { balls } = await (await fetch(`${base}/api/matches/demo/balls?since=0`)).json();
const lastSeq = balls.at(-1)?.seq ?? 0;
// Every client replays up to 100 stored balls, then carries on live.
const since = Math.max(0, lastSeq - 100);
const url = `${base.replace(/^http/, 'ws')}/ws?matchId=demo&since=${since}`;

const startedAt = Date.now();
const latencies = [];
const failures = [];
const results = await Promise.all(Array.from({ length: clients }, (_, i) => new Promise((resolve) => {
  const socket = new WebSocket(url);
  let last = since;
  let finished = false;
  socket.onmessage = (event) => {
    const frame = JSON.parse(event.data);
    if (frame.seq !== last + 1) failures.push(`client ${i}: got ${frame.seq} after ${last}`);
    last = frame.seq;
    const created = Date.parse(frame.data.createdAt);
    if (created > startedAt) latencies.push(Date.now() - created);
  };
  socket.onclose = () => {
    if (!finished) failures.push(`client ${i}: closed early`);
    resolve(last - since);
  };
  setTimeout(() => { finished = true; socket.close(); }, durationMs);
})));

latencies.sort((a, b) => a - b);
const p95 = latencies[Math.floor(latencies.length * 0.95)];
console.log({ clients, minReceived: Math.min(...results), liveSamples: latencies.length, p95Ms: p95 });
if (latencies.length === 0) failures.push('no live balls arrived');
if (p95 > 1000) failures.push(`p95 latency ${p95} ms is over 1000 ms`);
if (failures.length) {
  console.error(failures.slice(0, 10).join('\n'));
  process.exit(1);
}
console.log('PASS');
