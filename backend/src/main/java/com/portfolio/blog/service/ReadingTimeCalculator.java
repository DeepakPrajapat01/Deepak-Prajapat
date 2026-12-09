package com.portfolio.blog.service;

import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Code;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.IndentedCodeBlock;
import org.commonmark.node.Node;
import org.commonmark.node.Text;
import org.commonmark.parser.Parser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Server-side reading-time estimator for Markdown blog bodies.
 * Strips Markdown formatting syntax via CommonMark AST traversal before counting words.
 */
@Component
public class ReadingTimeCalculator {

	private final int wordsPerMinute;
	private final Parser parser = Parser.builder().build();

	public ReadingTimeCalculator(
			@Value("${portfolio.blog.reading-speed-wpm:200}") int wordsPerMinute) {
		this.wordsPerMinute = Math.max(50, wordsPerMinute);
	}

	/**
	 * Estimates reading time in minutes (minimum 1 minute for non-empty content).
	 */
	public int calculateMinutes(String markdown) {
		if (markdown == null || markdown.isBlank()) {
			return 1;
		}
		Node document = parser.parse(markdown);
		StringBuilder plainText = new StringBuilder();

		document.accept(new AbstractVisitor() {
			@Override
			public void visit(Text text) {
				plainText.append(' ').append(text.getLiteral());
			}

			@Override
			public void visit(Code code) {
				plainText.append(' ').append(code.getLiteral());
			}

			@Override
			public void visit(FencedCodeBlock fencedCodeBlock) {
				plainText.append(' ').append(fencedCodeBlock.getLiteral());
			}

			@Override
			public void visit(IndentedCodeBlock indentedCodeBlock) {
				plainText.append(' ').append(indentedCodeBlock.getLiteral());
			}
		});

		String trimmed = plainText.toString().trim();
		if (trimmed.isEmpty()) {
			return 1;
		}
		int wordCount = trimmed.split("\\s+").length;
		return Math.max(1, (int) Math.ceil((double) wordCount / wordsPerMinute));
	}
}
