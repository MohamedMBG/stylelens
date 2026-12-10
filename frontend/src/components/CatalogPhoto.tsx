import { useState } from 'react'
import type { SearchItem } from '../api'

const ORIGINAL = 'https://www.kaggle.com/api/v1/datasets/download/paramaggarwal/fashion-product-images-dataset/fashion-dataset%2Fimages%2F'

export function CatalogPhoto({ item, first }: { item: SearchItem; first: boolean }) {
  const [originalFailed, setOriginalFailed] = useState(false)
  const [missing, setMissing] = useState(false)
  const eligible = import.meta.env.VITE_CATALOG_HD === 'true'
    && Number.isSafeInteger(item.id) && item.id > 0
    && item.imageUrl === `/images/${item.id}.jpg`
  const useOriginal = eligible && !originalFailed

  return <img
    src={useOriginal ? `${ORIGINAL}${item.id}.jpg` : item.imageUrl}
    alt={item.name || 'Article similaire'}
    loading={first ? 'eager' : 'lazy'}
    decoding="async"
    referrerPolicy="no-referrer"
    className={missing ? 'card__img--missing' : undefined}
    onError={() => useOriginal ? setOriginalFailed(true) : setMissing(true)}
  />
}