import { createContext, useContext } from "react";

export const NotifyContext = createContext(() => {});

/** Shows a toast: `const notify = useNotify(); notify("Saved", "success")`. */
export function useNotify() {
  return useContext(NotifyContext);
}
