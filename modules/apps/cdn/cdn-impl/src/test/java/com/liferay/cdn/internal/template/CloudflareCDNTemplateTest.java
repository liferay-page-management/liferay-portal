/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.template;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Arrays;

import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CloudflareCDNTemplateTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_cdnConfiguration.serviceId()
		).thenReturn(
			_SERVICE_ID
		);

		Mockito.when(
			_http.URLtoString(Mockito.any(Http.Options.class))
		).thenAnswer(
			invocation -> {
				_options = invocation.getArgument(0);

				Http.Response response = _options.getResponse();

				response.setResponseCode(_STATUS);

				return null;
			}
		);

		ReflectionTestUtil.setFieldValue(
			_cloudflareCDNTemplate, "_http", _http);
	}

	@Test
	public void testGetCDNCacheControlHeaderName() {
		Assert.assertEquals(
			"CDN-Cache-Control",
			_cloudflareCDNTemplate.getCDNCacheControlHeaderName());
	}

	@Test
	public void testPurgeAll() throws Exception {
		Assert.assertEquals(
			_STATUS,
			_cloudflareCDNTemplate.purgeAll(
				_cdnConfiguration, _CREDENTIAL, true));

		_assertOptions(
			"{\"purge_everything\":true}",
			StringBundler.concat(
				"https://api.cloudflare.com/client/v4/zones/", _SERVICE_ID,
				"/purge_cache"));
	}

	@Test
	public void testPurgeCacheTags() throws Exception {
		String endpoint = RandomTestUtil.randomString();

		Mockito.when(
			_cdnConfiguration.endpoint()
		).thenReturn(
			endpoint
		);

		Assert.assertEquals(
			_STATUS,
			_cloudflareCDNTemplate.purgeCacheTags(
				Arrays.asList("a", "b"), _cdnConfiguration, _CREDENTIAL, true));

		_assertOptions(
			"{\"tags\":[\"a\",\"b\"]}",
			StringBundler.concat(
				endpoint, "/client/v4/zones/", _SERVICE_ID, "/purge_cache"));
	}

	private void _assertOptions(String content, String location) {
		Assert.assertEquals(
			"Bearer " + _CREDENTIAL, _options.getHeader("Authorization"));
		Assert.assertEquals(location, _options.getLocation());
		Assert.assertTrue(_options.isPost());

		Http.Body body = _options.getBody();

		Assert.assertEquals(content, body.getContent());
		Assert.assertEquals(
			ContentTypes.APPLICATION_JSON, body.getContentType());
	}

	private static final String _CREDENTIAL = RandomTestUtil.randomString();

	private static final String _SERVICE_ID = RandomTestUtil.randomString();

	private static final int _STATUS = RandomTestUtil.randomInt();

	private final CDNConfiguration _cdnConfiguration = Mockito.mock(
		CDNConfiguration.class);
	private final CloudflareCDNTemplate _cloudflareCDNTemplate =
		new CloudflareCDNTemplate();
	private final Http _http = Mockito.mock(Http.class);
	private Http.Options _options;

}