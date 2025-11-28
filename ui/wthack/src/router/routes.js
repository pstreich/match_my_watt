const routes = [
  {
    path: '/',
    component: () => import('layouts/MainLayout.vue'),
    children: [
      { path: '', component: () => import('pages/IndexPage.vue') },
      { path: 'browse', component: () => import('pages/BrowsePage.vue') },
      { path: 'swipe', component: () => import('pages/SwipePage.vue') },
      { path: 'profile/:id', component: () => import('pages/ProfileDetail.vue') },
      { path: 'matches', component: () => import('pages/MatchesPage.vue') },
      { path: 'partners', component: () => import('pages/PartnersPage.vue') },
      { path: 'messages', component: () => import('pages/MessagesPage.vue') },
    ],
  },

  // Always leave this as last one,
  // but you can also remove it
  {
    path: '/:catchAll(.*)*',
    component: () => import('pages/ErrorNotFound.vue'),
  },
]

export default routes
