/**
 * Copyright (c) 2026 SPDX contributors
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
import java.text.SimpleDateFormat;
import java.util.Date;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.spdx.core.IModelCopyManager;
import org.spdx.library.ModelCopyManager;
import org.spdx.library.SpdxModelFactory;
import org.spdx.library.model.v3_0_1.SpdxConstantsV3;
import org.spdx.library.model.v3_0_1.core.CreationInfo;
import org.spdx.licenselistpublisher.ListedExceptionContainer;
import org.spdx.licenselistpublisher.ListedLicenseContainer;
import org.spdx.licensexml.LicenseXmlDocument;
import org.spdx.licensexml.XmlLicenseProvider;
import org.spdx.storage.IModelStore;
import org.spdx.storage.simple.InMemSpdxStore;

/**
 * Tests for the SPDX 3 JSON-LD files written by {@link LicenseV3JsonLdFormatWriter}
 */
public class LicenseV3JsonLdFormatWriterTest {

	private static final String TEST_FILE_PATH = "TestFiles" + File.separator + "test-license.xml";
	private static final String LIST_VERSION = "3.2.2";
	private static final String RELEASE_DATE = new SimpleDateFormat(SpdxConstantsV3.SPDX_DATE_FORMAT).format(new Date());
	private static final String LIST_VERSION_ADDED_PROPERTY = "\"expandedlicensing_listVersionAdded\"";

	@Rule
	public TemporaryFolder outputFolder = new TemporaryFolder();

	private LicenseXmlDocument doc;
	private LicenseV3JsonLdFormatWriter writer;

	@Before
	public void setUp() throws Exception {
		SpdxModelFactory.init();
		IModelStore v3ModelStore = new InMemSpdxStore();
		IModelCopyManager copyManager = new ModelCopyManager();
		CreationInfo creationInfo = XmlLicenseProvider.createCreationInfo(v3ModelStore, copyManager, RELEASE_DATE, LIST_VERSION);
		doc = new LicenseXmlDocument(new File(TEST_FILE_PATH), new InMemSpdxStore(), v3ModelStore, copyManager, creationInfo);
		writer = new LicenseV3JsonLdFormatWriter(LIST_VERSION, RELEASE_DATE, outputFolder.getRoot());
	}

	private String readOutput(String id) throws Exception {
		return new String(Files.readAllBytes(outputFolder.getRoot().toPath().resolve(id + ".json")), StandardCharsets.UTF_8);
	}

	@Test
	public void testListVersionAddedWrittenForLicenses() throws Exception {
		for (ListedLicenseContainer license : doc.getListedLicenses()) {
			writer.writeLicense(license, false, null);
		}
		String json = readOutput("test-id");
		assertTrue(json.contains(LIST_VERSION_ADDED_PROPERTY));
		assertTrue(json.contains("\"3.25\""));
		// The deprecated test license has an empty listVersionAdded attribute
		assertFalse(readOutput("test-dep").contains(LIST_VERSION_ADDED_PROPERTY));
	}

	@Test
	public void testListVersionAddedWrittenForExceptions() throws Exception {
		for (ListedExceptionContainer exception : doc.getLicenseExceptions()) {
			writer.writeException(exception);
		}
		String json = readOutput("test-ex");
		assertTrue(json.contains(LIST_VERSION_ADDED_PROPERTY));
		assertTrue(json.contains("\"3.26\""));
	}
}
