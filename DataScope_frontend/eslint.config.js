import js from "@eslint/js";
import pluginVue from "eslint-plugin-vue";
import eslintPluginPrettierRecommended from "eslint-plugin-prettier/recommended";

export default [
  // 基础JS规则
  js.configs.recommended,
  // Vue 3 推荐规则
  ...pluginVue.configs["flat/essential"],
  // 自定义规则
  {
    rules: {
      "vue/multi-word-component-names": "off" // 关闭组件名多单词强制规则（按需）
    }
  },
  // Prettier规则（最后加载，覆盖冲突规则）
  eslintPluginPrettierRecommended
];