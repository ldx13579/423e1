import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/register/index.vue'),
    meta: { title: '注册' }
  },
  {
    path: '/',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'question',
        name: 'Question',
        component: () => import('@/views/question/index.vue'),
        meta: { title: '题库管理' }
      },
      {
        path: 'paper',
        name: 'Paper',
        component: () => import('@/views/paper/index.vue'),
        meta: { title: '试卷管理' }
      },
      {
        path: 'paper/generate',
        name: 'PaperGenerate',
        component: () => import('@/views/paper/generate.vue'),
        meta: { title: '自动组卷' }
      },
      {
        path: 'exam/list',
        name: 'ExamList',
        component: () => import('@/views/exam/list.vue'),
        meta: { title: '我的考试' }
      },
      {
        path: 'exam/result/:recordId',
        name: 'ExamResult',
        component: () => import('@/views/exam/result.vue'),
        meta: { title: '考试结果' }
      }
    ]
  },
  {
    path: '/exam/:paperId',
    name: 'Exam',
    component: () => import('@/views/exam/index.vue'),
    meta: { title: '在线考试' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  document.title = to.meta.title ? `${to.meta.title} - 在线考试系统` : '在线考试系统'
  
  const token = localStorage.getItem('token')
  const publicPaths = ['/login', '/register']
  
  if (publicPaths.includes(to.path)) {
    if (token) {
      next('/')
    } else {
      next()
    }
  } else {
    if (token) {
      next()
    } else {
      next('/login')
    }
  }
})

export default router
