/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.configuration.admin.display;

import com.liferay.cdn.internal.purge.CDNManualPurgeHelper;
import com.liferay.cdn.purge.CDNPurgeManager;
import com.liferay.configuration.admin.display.ConfigurationScreen;
import com.liferay.configuration.admin.display.ConfigurationScreenWrapper;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.settings.configuration.admin.display.PortalSettingsConfigurationScreenContributor;
import com.liferay.portal.settings.configuration.admin.display.PortalSettingsConfigurationScreenFactory;

import jakarta.servlet.ServletContext;

import java.util.Locale;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = ConfigurationScreen.class)
public class CDNPortalSettingsConfigurationScreenWrapper
	extends ConfigurationScreenWrapper {

	@Override
	protected ConfigurationScreen getConfigurationScreen() {
		return _portalSettingsConfigurationScreenFactory.create(
			new CDNPortalSettingsConfigurationScreenContributor());
	}

	@Reference
	private CDNPurgeManager _cdnPurgeManager;

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private Language _language;

	@Reference
	private PortalSettingsConfigurationScreenFactory
		_portalSettingsConfigurationScreenFactory;

	@Reference(target = "(osgi.web.symbolicname=com.liferay.cdn.impl)")
	private ServletContext _servletContext;

	private class CDNPortalSettingsConfigurationScreenContributor
		implements PortalSettingsConfigurationScreenContributor {

		@Override
		public String getCategoryKey() {
			return "cdn";
		}

		@Override
		public String getJspPath() {
			return "/configuration/instance_purge.jsp";
		}

		@Override
		public String getKey() {
			return "cdn-instance-purge";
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
		public boolean isVisible() {
			if (_cdnPurgeManager.isEnabled(CompanyThreadLocal.getCompanyId()) &&
				CDNManualPurgeHelper.isFullManualPurgeScope(
					_configurationProvider)) {

				return true;
			}

			return false;
		}

	}

}