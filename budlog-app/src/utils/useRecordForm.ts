import { onLoad } from "@dcloudio/uni-app";
import { ref } from "vue";
import { ensureAccess } from "./guard";

type Options = Record<string, string | undefined>;

export function useRecordForm(initialize: (options: Options) => Promise<void>) {
  const loading = ref(true);
  const loadError = ref("");
  let options: Options = {};

  async function retry() {
    loading.value = true;
    loadError.value = "";
    try {
      if (!(await ensureAccess())) {
        loadError.value = "请先验证家庭访问密码";
        return;
      }
      if (options.id != null && (!Number.isSafeInteger(Number(options.id)) || Number(options.id) <= 0)) {
        throw new Error("记录编号无效，请返回列表重新选择");
      }
      await initialize(options);
    } catch (error) {
      loadError.value = (error instanceof Error && error.message) || "加载失败，请重试";
    } finally {
      loading.value = false;
    }
  }

  onLoad((query) => {
    options = query || {};
    void retry();
  });
  return { loading, loadError, retry };
}
