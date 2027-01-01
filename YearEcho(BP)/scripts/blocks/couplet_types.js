export function coupletLayout(type) {
  const part = /^yearecho:couplet_[a-z0-9_]+_(upper|lower|single|wide)$/.exec(type)?.[1];
  if (part === "upper" || part === "lower") return "vertical";
  return part;
}
