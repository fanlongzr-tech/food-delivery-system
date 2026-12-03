export const PACK_FEE = 2

export function totalWithPack(amount) {
  return (Number(amount || 0) + PACK_FEE).toFixed(2)
}
