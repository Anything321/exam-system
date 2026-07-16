import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

import AdminLayout from '@/layouts/AdminLayout.vue'
import StudentLayout from '@/layouts/StudentLayout.vue'
import AdminExamRecordListView from '@/views/admin/AdminExamRecordListView.vue'
import AdminHomeView from '@/views/admin/AdminHomeView.vue'
import ExamManageView from '@/views/admin/ExamManageView.vue'
import QuestionManageView from '@/views/admin/QuestionManageView.vue'
import StudentManageView from '@/views/admin/StudentManageView.vue'
import LoginView from '@/views/LoginView.vue'
import StudentExamListView from '@/views/student/StudentExamListView.vue'
import StudentExamPaperView from '@/views/student/StudentExamPaperView.vue'
import StudentExamResultView from '@/views/student/StudentExamResultView.vue'
import StudentHomeView from '@/views/student/StudentHomeView.vue'
import { useUserStore } from '@/stores/user'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: LoginView,
  },
  {
    path: '/admin',
    component: AdminLayout,
    children: [
      {
        path: '',
        name: 'admin-home',
        component: AdminHomeView,
      },
      {
        path: 'questions',
        name: 'admin-questions',
        component: QuestionManageView,
      },
      {
        path: 'exams',
        name: 'admin-exams',
        component: ExamManageView,
      },
      {
        path: 'students',
        name: 'admin-students',
        component: StudentManageView,
      },
      {
        path: 'exams/:examId/records',
        name: 'admin-exam-records',
        component: AdminExamRecordListView,
      },
    ],
  },
  {
    path: '/student',
    component: StudentLayout,
    children: [
      {
        path: '',
        name: 'student-home',
        component: StudentHomeView,
      },
      {
        path: 'exams',
        name: 'student-exams',
        component: StudentExamListView,
      },
      {
        path: 'exams/records/:recordId/paper',
        name: 'student-exam-paper',
        component: StudentExamPaperView,
      },
      {
        path: 'exams/records/:recordId/result',
        name: 'student-exam-result',
        component: StudentExamResultView,
      },
    ],
  },
  {
    path: '/',
    redirect: '/login',
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/login',
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  const userStore = useUserStore()
  const businessRoute = to.path.startsWith('/admin') || to.path.startsWith('/student')

  if (to.path === '/login' && userStore.isLoggedIn) {
    return userStore.role === 'STUDENT' ? '/student' : '/admin'
  }

  if (businessRoute && !userStore.isLoggedIn) {
    return '/login'
  }

  if (to.path.startsWith('/admin') && userStore.role === 'STUDENT') {
    return '/student'
  }

  if (to.path.startsWith('/student') && (userStore.role === 'ADMIN' || userStore.role === 'TEACHER')) {
    return '/admin'
  }

  return true
})

export default router
