<template>
  <div class="category-page">
    <!-- 左侧分类导航 -->
    <div class="sidebar">
      <div v-for="cat in categories" :key="cat.id"
           :class="['cat-item', { active: activeId === cat.id }]"
           @click="selectCategory(cat.id)">
        {{ cat.icon }} {{ cat.name }}
      </div>
    </div>
    <!-- 右侧商品列表 -->
    <div class="content">
      <h3>{{ activeName }}</h3>
      <div class="product-grid">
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
      <p v-if="!products.length && !loading" class="empty">该分类暂无商品</p>
      <p v-if="loading" class="empty">加载中...</p>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import api from '../api'
import toast from '../utils/toast'

const route = useRoute()
const categories = ref([])
const products = ref([])
const activeId = ref(null)
const loading = ref(false)

/** 当前选中分类的名称 */
const activeName = computed(() => {
  const cat = categories.value.find(c => c.id === activeId.value)
  return cat ? cat.name : '全部商品'
})

/** 切换分类，加载对应商品 */
const selectCategory = async (id) => {
  activeId.value = id
  loading.value = true
  try {
    const res = await api.getProducts(id)
    products.value = res.data.data || []
  } catch (e) {
    toast.error('加载商品失败')
  } finally {
    loading.value = false
  }
}

/** 初始化：加载分类列表，默认选中 URL 参数指定的分类或第一个 */
onMounted(async () => {
  try {
    const res = await api.getCategories()
    categories.value = res.data.data || []
    const qid = route.query.id ? Number(route.query.id) : categories.value[0]?.id
    if (qid) selectCategory(qid)
  } catch (e) {
    toast.error('加载分类失败')
  }
})
</script>

<style scoped>
.category-page { display: flex; gap: 24px; }
.sidebar { width: 170px; background: #fff; border-radius: 12px; padding: 8px 0; align-self: flex-start; position: sticky; top: 84px; box-shadow: 0 2px 12px rgba(0,0,0,0.04); }
.cat-item { padding: 14px 18px; cursor: pointer; font-size: 14px; transition: all 0.2s; }
.cat-item:hover { background: #fff5f0; color: #ff5000; }
.cat-item.active { background: linear-gradient(90deg, #fff5f0, #fff); color: #ff5000; font-weight: 600; border-right: 3px solid #ff5000; }
.content { flex: 1; }
.content h3 { margin-bottom: 20px; font-size: 18px; color: #222; }
.empty { text-align: center; color: #999; padding: 60px; }
</style>
