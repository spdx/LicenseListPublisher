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
package org.spdx.licenselistpublisher;

import static org.junit.Assert.*;

import java.util.Optional;

import org.junit.Test;

/**
 * Tests for the per-license choice between the test text and the generated text
 */
public class LicenseRDFAGeneratorTest {

	@Test
	public void testUnspecifiedKeepsGlobalSetting() {
		assertTrue(LicenseRDFAGenerator.isUseTestText(true, Optional.empty()));
		assertFalse(LicenseRDFAGenerator.isUseTestText(false, Optional.empty()));
	}

	@Test
	public void testDefaultIsCanonical() {
		assertTrue(LicenseRDFAGenerator.DEFAULT_TEST_TEXT_CANONICAL);
		assertEquals(LicenseRDFAGenerator.isUseTestText(true, Optional.of(true)),
				LicenseRDFAGenerator.isUseTestText(true, Optional.empty()));
	}

	@Test
	public void testCanonical() {
		assertTrue(LicenseRDFAGenerator.isUseTestText(true, Optional.of(true)));
		assertFalse(LicenseRDFAGenerator.isUseTestText(false, Optional.of(true)));
	}

	@Test
	public void testNotCanonical() {
		assertFalse(LicenseRDFAGenerator.isUseTestText(true, Optional.of(false)));
		assertFalse(LicenseRDFAGenerator.isUseTestText(false, Optional.of(false)));
	}

	@Test
	public void testContainerDefaultsToUnspecified() {
		ListedLicenseContainer container = new ListedLicenseContainer(null, null);
		assertEquals(Optional.empty(), container.getTestTextCanonical());
		container.setTestTextCanonical(Optional.of(false));
		assertEquals(Optional.of(false), container.getTestTextCanonical());
	}
}
