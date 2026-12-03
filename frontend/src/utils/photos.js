const PHOTOS = {
  'Kung Pao Chicken': '/photos/dish-kungpao.jpg',
  'Mapo Tofu': '/photos/dish-mapo.jpg',
  'Iced Lemon Tea': '/photos/dish-lemon-tea.jpg',
  'Braised Beef Noodle': '/photos/dish-brisket.jpg'
}

export function dishPhoto(name) {
  return PHOTOS[name] || ''
}

export const PHOTO_CREDIT =
  'Photographs: KAM KONG FENG DIM, Jacklee, N509FZ, ZhengZhou, Ceeseven, Peachyeung316, Fanem WOO Huauimgy SAA — CC BY 2.0 / CC BY-SA 4.0, via Wikimedia Commons'
