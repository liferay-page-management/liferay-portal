/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.internal.renderer;

import com.liferay.info.item.ClassPKInfoItemIdentifier;
import com.liferay.info.item.InfoItemIdentifier;
import com.liferay.info.item.InfoItemReference;
import com.liferay.layout.markdown.configuration.LayoutMarkdownGroupConfiguration;
import com.liferay.layout.markdown.converter.LayoutMarkdownConverter;
import com.liferay.layout.markdown.renderer.MarkdownRenderer;
import com.liferay.layout.renderer.LayoutPreviewRenderer;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.cache.PortalCache;
import com.liferay.portal.kernel.cache.SingleVMPool;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Balázs Sáfrány-Kovalik
 */
@Component(service = MarkdownRenderer.class)
public class LayoutMarkdownRenderer implements MarkdownRenderer {

	@Override
	public String render(InfoItemReference infoItemReference, Locale locale)
		throws Exception {

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setProductionModeWithSafeCloseable()) {

			Layout layout = _layoutLocalService.getLayout(
				_getClassPK(infoItemReference));

			int timeToLive = _getTimeToLive(layout);

			if (timeToLive <= 0) {
				return _render(layout, locale);
			}

			return _getMarkdown(layout, locale, timeToLive);
		}
	}

	@Activate
	protected void activate() {
		_portalCache =
			(PortalCache<String, String>)_singleVMPool.getPortalCache(
				LayoutMarkdownRenderer.class.getName());
	}

	@Deactivate
	protected void deactivate() {
		_locks.clear();

		_portalCache.removeAll();
	}

	private long _getClassPK(InfoItemReference infoItemReference) {
		InfoItemIdentifier infoItemIdentifier =
			infoItemReference.getInfoItemIdentifier();

		if (!(infoItemIdentifier instanceof ClassPKInfoItemIdentifier)) {
			throw new IllegalArgumentException(
				"Unsupported info item identifier " + infoItemIdentifier);
		}

		ClassPKInfoItemIdentifier classPKInfoItemIdentifier =
			(ClassPKInfoItemIdentifier)infoItemIdentifier;

		return classPKInfoItemIdentifier.getClassPK();
	}

	private String _getMarkdown(Layout layout, Locale locale, int timeToLive)
		throws Exception {

		String key = StringBundler.concat(
			layout.getPlid(), StringPool.POUND,
			LocaleUtil.toLanguageId(locale));

		String markdown = _portalCache.get(key);

		if (markdown != null) {
			return markdown;
		}

		synchronized (_locks.computeIfAbsent(key, lockKey -> new Object())) {
			markdown = _portalCache.get(key);

			if (markdown != null) {
				return markdown;
			}

			markdown = _render(layout, locale);

			_portalCache.put(key, markdown, timeToLive);
		}

		return markdown;
	}

	private int _getTimeToLive(Layout layout) throws Exception {
		LayoutMarkdownGroupConfiguration layoutMarkdownGroupConfiguration =
			_configurationProvider.getGroupConfiguration(
				LayoutMarkdownGroupConfiguration.class, layout.getCompanyId(),
				layout.getGroupId());

		int markdownCacheExpirationTime =
			layoutMarkdownGroupConfiguration.markdownCacheExpirationTime();

		if (markdownCacheExpirationTime <= 0) {
			return 0;
		}

		return (int)(markdownCacheExpirationTime * Time.MINUTE / Time.SECOND);
	}

	private String _render(Layout layout, Locale locale) throws Exception {
		return _layoutMarkdownConverter.convert(
			_layoutPreviewRenderer.renderContent(
				layout, locale,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid())));
	}

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutMarkdownConverter _layoutMarkdownConverter;

	@Reference
	private LayoutPreviewRenderer _layoutPreviewRenderer;

	private final Map<String, Object> _locks = new ConcurrentHashMap<>();
	private PortalCache<String, String> _portalCache;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Reference
	private SingleVMPool _singleVMPool;

}