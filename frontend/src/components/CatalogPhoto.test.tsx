import { fireEvent, render, screen } from '@testing-library/react'
import { afterEach, expect, it, vi } from 'vitest'
import type { SearchItem } from '../api'
import { CatalogPhoto } from './CatalogPhoto'

const item: SearchItem = { id: 8103, name: 'Black trainer', score: .9, imageUrl: '/images/8103.jpg',
  masterCategory: 'Footwear', articleType: 'Sports Shoes', subCategory: 'Shoes', gender: null, baseColour: 'Black' }

afterEach(() => vi.unstubAllEnvs())

it('loads the original without a referrer and falls back once', () => {
  vi.stubEnv('VITE_CATALOG_HD', 'true')
  render(<CatalogPhoto item={item} first />)
  const img = screen.getByRole('img', { name: item.name })
  expect(img).toHaveAttribute('src', expect.stringMatching(/^https:\/\/www\.kaggle\.com\/.+%2F8103\.jpg$/))
  expect(img).toHaveAttribute('referrerpolicy', 'no-referrer')
  expect(img).toHaveAttribute('loading', 'eager')
  fireEvent.error(img)
  expect(img).toHaveAttribute('src', item.imageUrl)
  fireEvent.error(img)
  expect(img).toHaveClass('card__img--missing')
  expect(img).toHaveAttribute('src', item.imageUrl)
})

it('does not send requests for another catalogue or an invalid ID', () => {
  vi.stubEnv('VITE_CATALOG_HD', 'true')
  render(<CatalogPhoto item={{ ...item, id: -1, imageUrl: '/images/-1.jpg' }} first={false} />)
  const img = screen.getByRole('img')
  expect(img).toHaveAttribute('src', '/images/-1.jpg')
  expect(img).toHaveAttribute('loading', 'lazy')
})

it('keeps local photos when HD is not enabled', () => {
  vi.stubEnv('VITE_CATALOG_HD', 'false')
  render(<CatalogPhoto item={item} first />)
  expect(screen.getByRole('img')).toHaveAttribute('src', item.imageUrl)
})