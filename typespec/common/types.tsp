namespace Airlines.Core;

@format("uuid")
scalar uuid extends string;

/** Уникален для команды. При сетевом повторе клиент сохраняет ключ и параметры. */
@minLength(1)
scalar CommandKey extends string;
