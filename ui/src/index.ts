import { definePlugin, type PluginTab } from "@halo-dev/ui-shared";
import { markRaw } from "vue";
import ReviewList from "./views/ReviewList.vue";

export default definePlugin({
  components: {},
  routes: [],
  ucRoutes: [],
  extensionPoints: {
    "plugin:self:tabs:create": (): PluginTab[] => [
      {
        id: "cleanup-banner:review-list",
        label: "待完善文章",
        component: markRaw(ReviewList),
        permissions: [],
      },
    ],
  },
});
