package com.allenmod.allen;

/** Tarefas que o Allen faz sozinho enquanto o jogador está por perto. */
public enum Task {
	NONE, WOOD, ORE, CROPS;

	public static Task byId(int id) {
		Task[] v = values();
		return id >= 0 && id < v.length ? v[id] : NONE;
	}
}
