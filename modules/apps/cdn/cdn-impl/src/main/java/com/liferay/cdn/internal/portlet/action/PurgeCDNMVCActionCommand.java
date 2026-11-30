/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.portlet.action;

import com.liferay.cdn.internal.purge.CDNManualPurgeHelper;
import com.liferay.cdn.purge.CDNPurgeManager;
import com.liferay.configuration.admin.constants.ConfigurationAdminPortletKeys;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.exception.NoSuchLayoutException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCActionCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = {
		"jakarta.portlet.name=" + ConfigurationAdminPortletKeys.INSTANCE_SETTINGS,
		"jakarta.portlet.name=" + ConfigurationAdminPortletKeys.SITE_SETTINGS,
		"mvc.command.name=/cdn/purge"
	},
	service = MVCActionCommand.class
)
public class PurgeCDNMVCActionCommand extends BaseMVCActionCommand {

	@Activate
	protected void activate() {
		_cdnManualPurgeHelper = new CDNManualPurgeHelper(
			_cdnPurgeManager, _configurationProvider, _groupLocalService,
			_groupModelResourcePermission, _layoutLocalService);
	}

	@Override
	protected void doProcessAction(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws Exception {

		ThemeDisplay themeDisplay = (ThemeDisplay)actionRequest.getAttribute(
			WebKeys.THEME_DISPLAY);

		String cmd = ParamUtil.getString(actionRequest, Constants.CMD);

		if (cmd.equals("all")) {
			_cdnManualPurgeHelper.purgeAll(
				themeDisplay.getCompanyId(),
				themeDisplay.getPermissionChecker());
		}
		else if (cmd.equals("cacheTags")) {
			_cdnManualPurgeHelper.purgeCacheTags(
				ParamUtil.getString(actionRequest, "cacheTags"),
				themeDisplay.getCompanyId(),
				themeDisplay.getPermissionChecker());
		}
		else if (cmd.equals("group")) {
			_cdnManualPurgeHelper.purgeGroup(
				ParamUtil.getLong(actionRequest, "liveGroupId"),
				themeDisplay.getPermissionChecker());
		}
		else if (cmd.equals("layout")) {
			try {
				_cdnManualPurgeHelper.purgeLayout(
					ParamUtil.getString(actionRequest, "friendlyURL"),
					ParamUtil.getLong(actionRequest, "liveGroupId"),
					themeDisplay.getPermissionChecker());
			}
			catch (NoSuchLayoutException noSuchLayoutException) {
				SessionErrors.add(
					actionRequest, noSuchLayoutException.getClass());
			}
		}

		sendRedirect(actionRequest, actionResponse);
	}

	private CDNManualPurgeHelper _cdnManualPurgeHelper;

	@Reference
	private CDNPurgeManager _cdnPurgeManager;

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference(
		target = "(model.class.name=com.liferay.portal.kernel.model.Group)"
	)
	private ModelResourcePermission<Group> _groupModelResourcePermission;

	@Reference
	private LayoutLocalService _layoutLocalService;

}