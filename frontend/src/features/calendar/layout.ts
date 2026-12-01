/** Place each interval in the first free lane of its overlapping group. */
export function overlapLanes<T extends { from: number; to: number }>(
  items: T[],
) {
  const groups: {
    items: (T & { lane: number })[];
    ends: number[];
    end: number;
  }[] = [];
  for (const item of [...items].sort(
    (a, b) => a.from - b.from || b.to - a.to,
  )) {
    let group = groups.at(-1);
    if (!group || group.end <= item.from) {
      group = { items: [], ends: [], end: item.to };
      groups.push(group);
    }
    let lane = group.ends.findIndex((end) => end <= item.from);
    if (lane < 0) lane = group.ends.length;
    group.ends[lane] = item.to;
    group.end = Math.max(group.end, item.to);
    group.items.push({ ...item, lane });
  }
  return groups.flatMap((group) =>
    group.items.map((item) => ({ ...item, lanes: group.ends.length })),
  );
}
