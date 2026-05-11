import { createRouter, createWebHistory } from 'vue-router'
import ProjectListView from '../views/ProjectListView.vue'
import ProjectCreateView from '../views/ProjectCreateView.vue'
import ProjectDetailView from '../views/ProjectDetailView.vue'
import CompareView from '../views/CompareView.vue'

const routes = [
  { path: '/', component: ProjectListView },
  { path: '/projects/new', component: ProjectCreateView },
  { path: '/projects/:id', component: ProjectDetailView },
  { path: '/projects/:id/compare', component: CompareView }
]

export default createRouter({
  history: createWebHistory(),
  routes
})
