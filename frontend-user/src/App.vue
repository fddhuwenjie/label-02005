<template>
  <div id="app">
    <!-- 顶部导航栏 -->
    <header class="header">
      <div class="header-inner">
        <router-link to="/" class="logo">🛒 淘宝商城</router-link>
        <!-- 搜索栏 -->
        <div class="search-bar">
          <input v-model="keyword" placeholder="搜索商品..." @keyup.enter="doSearch" />
          <button @click="doSearch">搜索</button>
        </div>
        <!-- 导航链接 -->
        <nav class="nav-links">
          <router-link to="/category">分类</router-link>
          <router-link to="/cart">购物车</router-link>
          <template v-if="user">
            <router-link to="/orders">订单</router-link>
            <router-link to="/my-coupons">优惠券</router-link>
            <router-link to="/profile" class="user-name">{{ user.nickname }}</router-link>
            <a href="#" @click.prevent="handleLogout">退出</a>
          </template>
          <router-link v-else to="/login">登录</router-link>
        </nav>
      </div>
    </header>
    <!-- 页面主体内容 -->
    <main class="main-content">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted, provide } from 'vue'
import { useRouter } from 'vue-router'
import api from './api'
import toast from './utils/toast'

const router = useRouter()
const user = ref(null)
const keyword = ref('')

/** 执行搜索，跳转到搜索结果页 */
const doSearch = () => {
  if (keyword.value.trim()) {
    router.push({ path: '/search', query: { q: keyword.value.trim() } })
  } else {
    toast.warning('请输入搜索关键词')
  }
}

/** 退出登录 */
const handleLogout = async () => {
  try {
    await api.logout()
    user.value = null
    toast.success('已退出登录')
    router.push('/')
  } catch (e) {
    toast.error('退出失败，请重试')
  }
}

/** 刷新用户登录状态 */
const refreshUser = async () => {
  try {
    const res = await api.getUserInfo()
    if (res.data.code === 200) {
      user.value = res.data.data
    }
  } catch (e) {
    user.value = null
  }
}

onMounted(refreshUser)

// 通过 provide/inject 向子组件提供用户状态和刷新方法
provide('user', user)
provide('refreshUser', refreshUser)
</script>
