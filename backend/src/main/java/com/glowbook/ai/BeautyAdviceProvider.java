package com.glowbook.ai;

public interface BeautyAdviceProvider {
	boolean isConfigured();

	String answer(String question);
}
