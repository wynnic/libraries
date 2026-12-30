/** Nothing runs this. `tsc` checks which adverts the types let through, and which they don't. */
import type { AdvertToDraw, AdvertV2, AdvertV2WithPlayer } from '../src/index.ts'

const item = { kind: 'gear', id: 'Warp' }

export const drawn = (advert: AdvertV2, withPlayer: AdvertV2WithPlayer): AdvertToDraw[] => [
  advert,
  withPlayer,
  { item, type: 'sell', priceKind: 'open' },
  { sharedItem: 'characters', type: 'sell', done: true, price: 64 },
]

export const refused: AdvertToDraw[] = [
  // @ts-expect-error It has no item.
  { type: 'sell', priceKind: 'open' },
  // @ts-expect-error It doesn't say whether somebody sells the item or looks for it.
  { item, priceKind: 'open' },
  // @ts-expect-error It says nothing about the price, and isn't done.
  { item, type: 'sell', price: 64 },
  // @ts-expect-error What is sold has no asked price any more.
  { item, type: 'sell', done: true, priceKind: 'fixed', price: 64 },
  // @ts-expect-error Nor is it reserved.
  { item, type: 'sell', done: true, reserved: 1 },
]

// @ts-expect-error The price can be missing.
export const priceOf = ({ price }: AdvertV2): number => price
