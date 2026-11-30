/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.configuration.admin.display;

import com.liferay.cdn.purge.CDNPurgeManager;
import com.liferay.configuration.admin.display.ConfigurationScreen;
import com.liferay.configuration.admin.display.ConfigurationScreenWrapper;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.site.settings.configuration.admin.display.SiteSettingsConfigurationScreenContributor;
import com.liferay.site.settings.configuration.admin.display.SiteSettingsConfigurationScreenFactory;

import jakarta.servlet.ServletContext;

import java.util.Locale;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = ConfigurationScreen.class)
public class CDNSiteSettingsConfigurationScreenWrapper
	extends ConfigurationScreenWrapper {

	@Override
	protected ConfigurationScreen getConfigurationScreen() {
		return _siteSettingsConfigurationScreenFactory.create(
			new CDNSiteSettingsConfigurationScreenContributor());
	}

	@Reference
	private CDNPurgeManager _cdnPurgeManager;

	@Reference
	private Language _language;

	@Reference(target = "(osgi.web.symbolicname=com.liferay.cdn.impl)")
	private ServletContext _servletContext;

	@Reference
	private SiteSettingsConfigurationScreenFactory
		_siteSettingsConfigurationScreenFactory;

	private class CDNSiteSettingsConfigurationScreenContributor
		implements SiteSettingsConfigurationScreenContributor {

		@Override
		public String getCategoryKey() {
			return "cdn";
		}

		@Override
		public String getJspPath() {
			return "/configuration/site_purge.jsp";
		}

		@Override
		public String getKey() {
			return "cdn-site-purge";
		}

		@Override
		public String getName(Locale locale) {
			return _language.get(locale, "cdn-purge");
		}

		@Override
		public String getSaveMVCActionCommandName() {
			return "/cdn/purge";
		}

		@Override
		public ServletContext getServletContext() {
			return _servletContext;
		}

		@Override
		public boolean isVisible(Group group) {
			return _cdnPurgeManager.isEnabled(group.getCompanyId());
		}

	}

}