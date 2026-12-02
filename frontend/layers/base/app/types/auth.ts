import type { User } from "./user.ts"

export type AuthComposable = () => {
	user: MaybeRef<User | undefined | null>
}
