<template>
  <div>
    <h2>搜索结果：{{ keyword }}</h2>
    <!-- 搜索结果商品列表 -->
    <div v-if="products.length" class="product-grid" style="margin-top:16px">
      <div v-for="p in products" :key="p.id" class="card product-card"
           @click="$router.push(`/product/${p.id}`)">
        <img :src="p.image" :alt="p.name" @error="e => e.target.src='https://placehold.co/400x400/f0f0f0/999?text='+encodeURIComponent(p.name.slice(0,4))" />
        <div class="info">
          <div class="name">{{ p.name }}</div>
          <div class="price">¥{{ p.price }}</div>
          <div class="sales">已售 {{ p.sales }}件</div>
        </div>
      </div>
    </div>
    <p v-else-if="!loading" style="text-align:center;color:#999;padding:40px">未找到相关商品</p>
    <p v-else style="text-align:center;color:#999;padding:40px">搜索中...</p>
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import api from '../api'
import toast from '../utils/toast'

const route = useRoute()
const keyword = ref('')
const products = ref([])
const loading = ref(false)

/** 执行搜索 */
const doSearch = async () => {
  keyword.value = route.query.q || ''
  if (!keyword.value) return
  loading.value = true
  try {
    const res = await api.searchProducts(keyword.value)
    products.value = res.data.data || []
  } catch (e) {
    toast.error('搜索失败，请重试')
  } finally {
    loading.value = false
  }
}

onMounted(doSearch)
// 监听 URL 参数变化，重新搜索
watch(() => route.query.q, doSearch)
</script>
