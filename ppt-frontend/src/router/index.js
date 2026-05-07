import { createRouter, createWebHistory } from 'vue-router'
import ProjectListView from '../views/ProjectListView.vue'
import ProjectCreateView from '../views/ProjectCreateView.vue'
import ProjectDetailView from '../views/ProjectDetailView.vue'

const routes = [
  { path: '/', component: ProjectListView },
  { path: '/projects/new', component: ProjectCreateView },
  { path: '/projects/:id', component: ProjectDetailView }
]

export default createRouter({
  history: createWebHistory(),
  routes
})
