// Source - https://stackoverflow.com/a/63874264
// Posted by Equal
// Retrieved 2026-12-21, License - CC BY-SA 4.0

export type Common<A, B> = Pick<
	A,
	{
		[K in keyof A & keyof B]: A[K] extends B[K]
			? B[K] extends A[K]
				? K
				: never
			: never;
	}[keyof A & keyof B]
>
