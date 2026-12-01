/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.template;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.template.CDNTemplate;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.Validator;

import java.util.Collection;
import java.util.Collections;
import java.util.Locale;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = CDNTemplate.class)
public class CustomCDNTemplate implements CDNTemplate {

	@Override
	public String getCDNCacheControlHeaderName() {
		return "CDN-Cache-Control";
	}

	@Override
	public int getCacheTagHeaderMaxBytes() {
		return _CACHE_TAG_HEADER_MAX_BYTES;
	}

	@Override
	public String getCacheTagHeaderName() {
		return "Cache-Tag";
	}

	@Override
	public String getCacheTagHeaderSeparator() {
		return StringPool.COMMA;
	}

	@Override
	public String getKey() {
		return "custom";
	}

	@Override
	public int getMaxCacheTagsPerRequest() {
		return _MAX_CACHE_TAGS_PER_REQUEST;
	}

	@Override
	public String getName(Locale locale) {
		return _language.get(locale, "custom");
	}

	@Override
	public int purgeAll(
			CDNConfiguration cdnConfiguration, String credential, boolean soft)
		throws Exception {

		return _purge(
			Collections.emptyList(), cdnConfiguration, credential, true, soft);
	}

	@Override
	public int purgeCacheTags(
			Collection<String> cacheTags, CDNConfiguration cdnConfiguration,
			String credential, boolean soft)
		throws Exception {

		return _purge(cacheTags, cdnConfiguration, credential, false, soft);
	}

	private int _purge(
			Collection<String> cacheTags, CDNConfiguration cdnConfiguration,
			String credential, boolean purgeAll, boolean soft)
		throws Exception {

		Http.Options options = new Http.Options();

		if (Validator.isNotNull(credential)) {
			options.addHeader(
				HttpHeaders.AUTHORIZATION, "Bearer " + credential);
		}

		options.setBody(
			JSONUtil.put(
				"purgeAll", purgeAll
			).put(
				"soft", soft
			).put(
				"tags", JSONUtil.putAll(cacheTags.toArray())
			).toString(),
			ContentTypes.APPLICATION_JSON, StringPool.UTF8);
		options.setLocation(cdnConfiguration.endpoint());
		options.setPost(true);

		_http.URLtoString(options);

		Http.Response response = options.getResponse();

		return response.getResponseCode();
	}

	private static final int _CACHE_TAG_HEADER_MAX_BYTES = 16384;

	private static final int _MAX_CACHE_TAGS_PER_REQUEST = 256;

	@Reference
	private Http _http;

	@Reference
	private Language _language;

}