/**
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright (c) 2026 Yiyu Zhou
 *
 *   Licensed under the Apache License, Version 2.0 (the "License");
 *   you may not use this file except in compliance with the License.
 *   You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *   Unless required by applicable law or agreed to in writing, software
 *   distributed under the License is distributed on an "AS IS" BASIS,
 *   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *   See the License for the specific language governing permissions and
 *   limitations under the License.
 *
*/
package org.spdx.licenselistpublisher.licensegenerator;

import static org.junit.Assert.*;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.spdx.library.ModelCopyManager;
import org.spdx.library.SpdxModelFactory;
import org.spdx.library.model.v2.SpdxConstantsCompatV2;
import org.spdx.library.model.v2.license.SpdxListedLicense;
import org.spdx.licenselistpublisher.ListedLicenseContainer;
import org.spdx.storage.simple.InMemSpdxStore;

/**
 * Tests for word wrapping the text files of licenses
 */
public class LicenseTextFormatWriterTest {

	private static final int MAX = LicenseTextFormatWriter.MAX_LINE_CHARS;
	private static final String PARAGRAPH = "Permission is hereby granted, free of charge, to any person obtaining a copy "
			+ "of this software and associated documentation files (the \"Software\"), to deal in the Software "
			+ "without restriction, including without limitation the rights to use, copy, modify, merge, publish.";

	@Before
	public void setUp() {
		SpdxModelFactory.init();
	}

	@Test
	public void testShortLinesUnchanged() {
		assertEquals(Arrays.asList(""), LicenseTextFormatWriter.wrapLine("", MAX));
		assertEquals(Arrays.asList("   Short line."), LicenseTextFormatWriter.wrapLine("   Short line.", MAX));
		String exact = "x".repeat(MAX - 4) + " end";
		assertEquals(Arrays.asList(exact), LicenseTextFormatWriter.wrapLine(exact, MAX));
	}

	@Test
	public void testWrapsWithinLimit() {
		List<String> lines = LicenseTextFormatWriter.wrapLine(PARAGRAPH, MAX);
		assertTrue(lines.size() > 1);
		for (String line : lines) {
			assertTrue(line, line.length() <= MAX);
			assertEquals(line, line.strip(), line);
		}
		assertEquals(PARAGRAPH, String.join(" ", lines));
	}

	@Test
	public void testKeepsIndentation() {
		List<String> lines = LicenseTextFormatWriter.wrapLine("    " + PARAGRAPH, MAX);
		assertTrue(lines.size() > 1);
		for (String line : lines) {
			assertTrue(line, line.startsWith("    ") && !line.startsWith("     "));
			assertTrue(line, line.length() <= MAX);
		}
	}

	@Test
	public void testHangingIndentForListItems() {
		assertHangingIndent("   1. ", "      ");
		assertHangingIndent("a) ", "   ");
		assertHangingIndent("(iv) ", "     ");
		assertHangingIndent("  2.1 ", "      ");
		assertHangingIndent("- ", "  ");
		assertHangingIndent("* ", "  ");
	}

	@Test
	public void testColumnAfter() {
		assertEquals(0, LicenseTextFormatWriter.columnAfter("", 0));
		assertEquals(3, LicenseTextFormatWriter.columnAfter("abc", 0));
		assertEquals(8, LicenseTextFormatWriter.columnAfter("\t", 0));
		assertEquals(8, LicenseTextFormatWriter.columnAfter("ab\t", 0));
		assertEquals(16, LicenseTextFormatWriter.columnAfter("\t\t", 0));
		assertEquals(16, LicenseTextFormatWriter.columnAfter("\t", 8));
		assertEquals(9, LicenseTextFormatWriter.columnAfter("a", 8));
	}

	@Test
	public void testTabsCountAsDisplayColumns() {
		List<String> lines = LicenseTextFormatWriter.wrapLine("\t" + PARAGRAPH, MAX);
		assertTrue(lines.size() > 1);
		for (String line : lines) {
			assertTrue(line, line.startsWith("\t") && !line.startsWith("\t "));
			assertTrue(line, LicenseTextFormatWriter.columnAfter(line, 0) <= MAX);
		}
		String fits = "\t" + "x".repeat(MAX - 12) + " end";
		assertEquals(Arrays.asList(fits), LicenseTextFormatWriter.wrapLine(fits, MAX));
		String overflows = "\t" + "x".repeat(MAX - 11) + " end";
		assertEquals(2, LicenseTextFormatWriter.wrapLine(overflows, MAX).size());
	}

	@Test
	public void testHangingIndentAfterTabSeparatedMarker() {
		// "1." ends at column 2, so the tab after it reaches column 8
		assertHangingIndent("1.\t", " ".repeat(8));
		// The tab indentation is kept, and the marker and its tab span columns 8 to 16
		assertHangingIndent("\t(a)\t", "\t" + " ".repeat(8));
	}

	@Test
	public void testNoHangingIndentForOrdinaryText() {
		List<String> lines = LicenseTextFormatWriter.wrapLine("I " + PARAGRAPH, MAX);
		for (String line : lines) {
			assertFalse(line, line.startsWith(" "));
		}
	}

	@Test
	public void testLongWordOnItsOwnLine() {
		String url = "https://example.org/" + "a".repeat(MAX);
		List<String> lines = LicenseTextFormatWriter.wrapLine("See " + url + " for details.", MAX);
		assertEquals(Arrays.asList("See", url, "for details."), lines);
	}

	@Test
	public void testKeepsSpacingWithinLines() {
		String text = "First sentence.  Second sentence." + " word".repeat(20);
		List<String> lines = LicenseTextFormatWriter.wrapLine(text, MAX);
		assertTrue(lines.get(0), lines.get(0).startsWith("First sentence.  Second sentence."));
	}

	@Test
	public void testBlankLineUnchanged() {
		String blank = " ".repeat(MAX + 5);
		assertEquals(Arrays.asList(blank), LicenseTextFormatWriter.wrapLine(blank, MAX));
	}

	@Test
	public void testWriteLicense() throws Exception {
		InMemSpdxStore store = new InMemSpdxStore();
		SpdxListedLicense license = new SpdxListedLicense(store, SpdxConstantsCompatV2.LISTED_LICENSE_NAMESPACE_PREFIX,
				"Wrap-Test", new ModelCopyManager(), true);
		String text = "Title\n\n" + PARAGRAPH + "\n\n   1. " + PARAGRAPH;
		license.setLicenseText(text);
		ListedLicenseContainer container = new ListedLicenseContainer(license, null);
		Path directory = Files.createTempDirectory("text");
		try {
			LicenseTextFormatWriter writer = new LicenseTextFormatWriter(directory.toFile());
			Path written = directory.resolve("Wrap-Test.txt");

			writer.writeLicense(container, false, null, false);
			assertEquals(Arrays.asList(text.split("\\n")), Files.readAllLines(written, StandardCharsets.UTF_8));

			writer.writeLicense(container, false, null, true);
			List<String> wrapped = Files.readAllLines(written, StandardCharsets.UTF_8);
			assertEquals("Title", wrapped.get(0));
			assertEquals("", wrapped.get(1));
			for (String line : wrapped) {
				assertTrue(line, line.length() <= MAX);
			}
			int item = wrapped.indexOf(wrapped.stream().filter(line -> line.startsWith("   1. ")).findFirst().get());
			assertTrue(wrapped.get(item + 1).startsWith("      ") && !wrapped.get(item + 1).startsWith("       "));
		} finally {
			for (File file : directory.toFile().listFiles()) {
				file.delete();
			}
			Files.delete(directory);
		}
	}

	private static void assertHangingIndent(String marker, String hangingIndent) {
		List<String> lines = LicenseTextFormatWriter.wrapLine(marker + PARAGRAPH, MAX);
		assertTrue(lines.size() > 1);
		assertTrue(lines.get(0), lines.get(0).startsWith(marker));
		for (String line : lines.subList(1, lines.size())) {
			assertTrue(line, line.startsWith(hangingIndent) && !line.startsWith(hangingIndent + " "));
			assertTrue(line, LicenseTextFormatWriter.columnAfter(line, 0) <= MAX);
		}
	}
}
