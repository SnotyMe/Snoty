<script setup lang="ts">
import DotGrid from "../vue-bits/DotGrid.vue"
</script>

<template>
	<DotGrid
		:dot-size="5"
		:gap="50"
		base-color="#303030"
		active-color="#FFFFFF"
		:proximity="150"
		:speed-trigger="100"
		:shock-radius="400"
		:shock-strength="2"
		:tension="0"
		:glow="0"
		:stretch="0"
		:strength="0.5"
		:max-speed="5000"
		:resistance="750"
		:return-duration="0.5"
	/>
</template>
