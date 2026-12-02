import { createApp } from 'vue'
import { createPinia } from 'pinia'
import 'element-plus/dist/index.css'

import App from './App.vue'
import router from './router'
import './styles/tokens.css'
import './styles/base.css'
import './styles/user.css'
import './styles/admin.css'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.mount('#app')
