<template>
  <div>
    <!-- 分类快捷入口 -->
    <div class="category-bar">
      <div v-for="cat in categories" :key="cat.id" class="cat-item"
           @click="$router.push({ path: '/category', query: { id: cat.id } })">
        <span class="cat-icon">{{ cat.icon }}</span>
        <span class="cat-name">{{ cat.name }}</span>
      </div>
    </div>
    <!-- 热门商品推荐列表 -->
    <h2 class="section-title">热门推荐</h2>
    <div class="product-grid">
      <div v-for="p in products" :key="p.id" class="card product-card"
           @click="$router.push(`/product/${p.id}`)">
        <img :src="p.image" :alt="p.name" @error="e => e.target.src='https://placehold.co/400x400/f0f0f0/999?text='+encodeURIComponent(p.name.slice(0,4))" />
        <div class="info">
          <div class="name">{{ p.name }}</div>
          <div class="price">
            ¥{{ p.price }}
            <span v-if="p.originalPrice" class="original">¥{{ p.originalPrice }}</span>
          </div>
          <div class="sales">已售 {{ p.sales }}件</div>
        </div>
      </div>
    </div>
    <!-- 加载中提示 -->
    <p v-if="loading" class="loading-text">加载中...</p>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api from '../api'
import toast from '../utils/toast'

const categories = ref([])
const products = ref([])
const loading = ref(true)

/** 页面加载时并行获取分类和商品数据 */
onMounted(async () => {
  try {
    const [catRes, prodRes] = await Promise.all([api.getCategories(), api.getProducts()])
    categories.value = catRes.data.data || []
    products.value = prodRes.data.data || []
  } catch (e) {
    toast.error('数据加载失败，请刷新重试')
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.category-bar { display: grid; grid-template-columns: repeat(auto-fill, minmax(230px, 1fr)); gap: 20px; padding: 20px 0; margin-bottom: 8px; }
.cat-item { display: flex; flex-direction: column; align-items: center; padding: 20px 12px; background: #fff; border-radius: 12px; cursor: pointer; transition: all 0.3s; border: 1px solid rgba(0,0,0,0.04); }
.cat-item:hover { transform: translateY(-3px); box-shadow: 0 6px 16px rgba(0,0,0,0.08); background: #fff5f0; }
.cat-icon { font-size: 36px; }
.cat-name { font-size: 14px; margin-top: 10px; color: #555; font-weight: 500; }
.section-title { font-size: 20px; margin: 24px 0 16px; font-weight: 700; color: #222; position: relative; padding-left: 14px; }
.section-title::before { content: ''; position: absolute; left: 0; top: 4px; bottom: 4px; width: 4px; background: linear-gradient(180deg, #ff5000, #ff7700); border-radius: 2px; }
.loading-text { text-align: center; color: #999; padding: 60px; font-size: 15px; }
</style>
