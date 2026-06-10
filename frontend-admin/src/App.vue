<template>
  <el-container style="height: 100vh">
    <el-header style="background: #001529; color: white; display: flex; align-items: center; font-size: 20px; font-weight: bold;">
      🛒 商城管理后台
    </el-header>
    <el-container>
      <el-main style="background: #f0f2f5; padding: 24px;">
        <CouponManage />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import CouponManage from './views/CouponManage.vue'
</script>

<style>
* { margin: 0; padding: 0; box-sizing: border-box; }
body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; }
</style>
