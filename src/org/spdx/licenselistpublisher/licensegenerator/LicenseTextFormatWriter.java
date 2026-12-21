/**
 * Copyright (c) 2017 Source Auditor Inc.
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
 */
package org.spdx.licenselistpublisher.licensegenerator;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.spdx.core.InvalidSPDXAnalysisException;
import org.spdx.library.model.v2.license.ListedLicenseException;
import org.spdx.library.model.v2.license.SpdxListedLicense;
import org.spdx.licenselistpublisher.ListedExceptionContainer;
import org.spdx.licenselistpublisher.ListedLicenseContainer;


/**
 * Writes licenses in a simple text format
 *
 * @author Gary O'Neall
 *
 */
public class LicenseTextFormatWriter implements ILicenseFormatWriter {

	static final int MAX_LINE_CHARS = 80;
	static final int TAB_WIDTH = 8;
	/**
	 * Matches the indentation of a line, followed by the list marker and the
	 * spaces after it if the line starts a list item, such as "1. ", "1.2 ",
	 * "a) ", "(iv) ", "- " or "* "
	 */
	private static final Pattern LINE_START = Pattern.compile(
			"^([ \\t]*)((?:\\(?(?:[0-9]+(?:\\.[0-9]+)*|[a-zA-Z]|[ivxlcdmIVXLCDM]+)[.)]|[0-9]+(?:\\.[0-9]+)+|\\([0-9a-zA-Z]+\\)|[-*•])[ \\t]+)?");
	private File textFolder;
	private Charset utf8 = Charset.forName("UTF-8");

	/**
	 * @param textFolder Folder to write the text files
	 */
	public LicenseTextFormatWriter(File textFolder) {
		this.textFolder = textFolder;
	}

	/**
	 * @return Folder to write the text files
	 */
	public File getTextFolder() {
		return textFolder;
	}

	/**
	 * @param textFolder Folder to write the text files
	 */
	public void setTextFolder(File textFolder) {
		this.textFolder = textFolder;
	}
	
	/**
	 * @param licenseContainer license to write
	 * @param deprecated true if deprecated
	 * @param deprecatedVersion version deprecated in
	 * @param wordWrapText if true, reformat the license text wrapping words
	 * @throws InvalidSPDXAnalysisException 
	 * @throws IOException 
	 */
	public void writeLicense(ListedLicenseContainer licenseContainer, boolean deprecated, String deprecatedVersion, boolean wordWrapText) throws InvalidSPDXAnalysisException, IOException {
		SpdxListedLicense license = licenseContainer.getV2ListedLicense();
		String licBaseHtmlFileName = LicenseHtmlFormatWriter.formLicenseHTMLFileName(license.getLicenseId());
		if (deprecated) {
			licBaseHtmlFileName = "deprecated_" + licBaseHtmlFileName;
		}
		Path textFilePath = Paths.get(textFolder.getPath(), licBaseHtmlFileName + ".txt");
		String[] lines = license.getLicenseText().split("\\n");
		List<String> wordWrappedLines = new ArrayList<String>();
		for (String line:lines) {
			if (wordWrapText) {
				wordWrappedLines.addAll(wrapLine(line, MAX_LINE_CHARS));
			} else {
				wordWrappedLines.add(line);
			}
		}
		Files.write(textFilePath, wordWrappedLines, utf8);
	}

	/**
	 * Word wraps a line of text.  Every resulting line fits within maxColumns
	 * unless a single word is longer.  The wrapped lines keep the indentation
	 * of the original line, and the continuation lines of a list item are
	 * indented to line up with the text after its marker.  Lines are only
	 * broken at spaces, and other spacing is kept as is.  Widths are measured
	 * in display columns, with a tab stop every TAB_WIDTH columns.
	 * @param line line of text without line breaks
	 * @param maxColumns maximum number of display columns on a line
	 * @return the wrapped lines
	 */
	static List<String> wrapLine(String line, int maxColumns) {
		List<String> retval = new ArrayList<String>();
		if (columnAfter(line, 0) <= maxColumns || line.isBlank()) {
			retval.add(line);
			return retval;
		}
		Matcher start = LINE_START.matcher(line);
		start.lookingAt();
		String indent = start.group(1);
		int indentColumns = columnAfter(indent, 0);
		// Spaces after the indentation reach the column where the text after a list marker starts
		String hangingIndent = start.group(2) == null ? indent
				: indent + " ".repeat(columnAfter(start.group(2), indentColumns) - indentColumns);
		if (columnAfter(hangingIndent, 0) >= maxColumns / 2) {
			hangingIndent = indent;
		}
		String prefix = indent;
		String rest = line.substring(indent.length());
		while (columnAfter(prefix + rest, 0) > maxColumns) {
			int prefixColumns = columnAfter(prefix, 0);
			int breakAt = -1;
			for (int space = rest.indexOf(' ', 1); space > 0; space = rest.indexOf(' ', space + 1)) {
				if (columnAfter(rest.substring(0, space).stripTrailing(), prefixColumns) > maxColumns) {
					break;
				}
				breakAt = space;
			}
			if (breakAt < 0) {
				// The next word is too long for the line, so it gets a line of its own
				breakAt = rest.indexOf(' ', 1);
				if (breakAt < 0) {
					break;
				}
			}
			retval.add(prefix + rest.substring(0, breakAt).stripTrailing());
			rest = rest.substring(breakAt).stripLeading();
			prefix = hangingIndent;
		}
		if (!rest.isEmpty()) {
			retval.add(prefix + rest);
		}
		return retval;
	}

	/**
	 * @param text text without line breaks
	 * @param column display column the text starts at
	 * @return display column after the text, with a tab stop every TAB_WIDTH columns
	 */
	static int columnAfter(String text, int column) {
		return text.codePoints().reduce(column, (col, c) -> c == '\t'
				? (col / TAB_WIDTH + 1) * TAB_WIDTH : col + 1);
	}

	/* (non-Javadoc)
	 * @see org.spdx.licenselistpublisher.licensegenerator.ILicenseFormatWriter#writeLicense(org.spdx.rdfparser.license.SpdxListedLicense, boolean)
	 */
	@Override
	public void writeLicense(ListedLicenseContainer licenseContainer, boolean deprecated, String deprecatedVersion) throws IOException, InvalidSPDXAnalysisException {
		writeLicense(licenseContainer, deprecated, deprecatedVersion, true);
	}

	@Override
	public void writeToC() throws IOException {
		// Don't need to do anything - no TOC

	}

	@Override
	public void writeException(ListedExceptionContainer exceptionContainer)
			throws IOException, InvalidSPDXAnalysisException {
		ListedLicenseException exception = exceptionContainer.getV2Exception();
		String exceptionHtmlFileName = LicenseHtmlFormatWriter.formLicenseHTMLFileName(exception.getLicenseExceptionId());
		Path textFilePath = Paths.get(textFolder.getPath(), exceptionHtmlFileName + ".txt");
		Files.write(textFilePath, Arrays.asList(exception.getLicenseExceptionText().split("\\n")), utf8);
	}
}
