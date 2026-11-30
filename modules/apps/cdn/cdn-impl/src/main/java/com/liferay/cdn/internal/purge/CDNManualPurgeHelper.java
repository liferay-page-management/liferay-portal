/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.purge;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.configuration.CDNSystemConfiguration;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.purge.CDNPurgeManager;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.module.configuration.ConfigurationException;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.util.Collection;
import java.util.Objects;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNManualPurgeHelper {

	public static boolean isFullManualPurgeScope(
		ConfigurationProvider configurationProvider) {

		try {
			CDNSystemConfiguration cdnSystemConfiguration =
				configurationProvider.getSystemConfiguration(
					CDNSystemConfiguration.class);

			return Objects.equals(
				cdnSystemConfiguration.manualPurgeScope(), "full");
		}
		catch (ConfigurationException configurationException) {
			_log.error(configurationException);

			return false;
		}
	}

	public CDNManualPurgeHelper(
		CDNPurgeManager cdnPurgeManager,
		ConfigurationProvider configurationProvider,
		GroupLocalService groupLocalService,
		ModelResourcePermission<Group> groupModelResourcePermission,
		LayoutLocalService layoutLocalService) {

		_cdnPurgeManager = cdnPurgeManager;
		_configurationProvider = configurationProvider;
		_groupLocalService = groupLocalService;
		_groupModelResourcePermission = groupModelResourcePermission;
		_layoutLocalService = layoutLocalService;
	}

	public void purgeAll(long companyId, PermissionChecker permissionChecker)
		throws PortalException {

		_checkFullManualPurgeScope(companyId, permissionChecker);

		_cdnPurgeManager.purgeAll(companyId);

		if (_log.isInfoEnabled()) {
			_log.info(
				StringBundler.concat(
					"User ", permissionChecker.getUserId(),
					" purged everything from the CDN of company ", companyId));
		}
	}

	public void purgeCacheTags(
			String cacheTagsString, long companyId,
			PermissionChecker permissionChecker)
		throws PortalException {

		_checkFullManualPurgeScope(companyId, permissionChecker);

		_purgeCacheTags(
			TransformUtil.transformToList(
				StringUtil.splitLines(cacheTagsString),
				line -> {
					String cacheTag = line.trim();

					if (Validator.isNull(cacheTag)) {
						return null;
					}

					return cacheTag;
				}),
			companyId, permissionChecker);
	}

	public void purgeGroup(long groupId, PermissionChecker permissionChecker)
		throws PortalException {

		Group group = _getGroup(groupId, permissionChecker);

		CDNCacheTagBuilder cdnCacheTagBuilder = _getCDNCacheTagBuilder(
			group.getCompanyId());

		if (group.isCompany()) {
			cdnCacheTagBuilder.add(
				Company.class.getName(), group.getCompanyId());
		}
		else {
			cdnCacheTagBuilder.add(Group.class.getName(), group.getGroupId());
		}

		_purgeCacheTags(
			cdnCacheTagBuilder.build(), group.getCompanyId(),
			permissionChecker);
	}

	public void purgeLayout(
			String friendlyURL, long groupId,
			PermissionChecker permissionChecker)
		throws PortalException {

		Group group = _getGroup(groupId, permissionChecker);

		Layout layout = _layoutLocalService.getFriendlyURLLayout(
			group.getGroupId(), false, friendlyURL);

		CDNCacheTagBuilder cdnCacheTagBuilder = _getCDNCacheTagBuilder(
			group.getCompanyId());

		cdnCacheTagBuilder.add(Layout.class.getName(), layout.getPlid());

		_purgeCacheTags(
			cdnCacheTagBuilder.build(), group.getCompanyId(),
			permissionChecker);
	}

	private void _checkFullManualPurgeScope(
			long companyId, PermissionChecker permissionChecker)
		throws PortalException {

		if (!permissionChecker.isCompanyAdmin(companyId)) {
			throw new PrincipalException.MustBeCompanyAdmin(permissionChecker);
		}

		if (!isFullManualPurgeScope(_configurationProvider)) {
			throw new PrincipalException(
				"The CDN manual purge scope is not \"full\"");
		}
	}

	private CDNCacheTagBuilder _getCDNCacheTagBuilder(long companyId)
		throws ConfigurationException {

		CDNConfiguration cdnConfiguration =
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, companyId);

		return new CDNCacheTagBuilder(cdnConfiguration.cacheTagNamespace());
	}

	private Group _getGroup(long groupId, PermissionChecker permissionChecker)
		throws PortalException {

		Group group = _groupLocalService.getGroup(groupId);

		_groupModelResourcePermission.check(
			permissionChecker, group, ActionKeys.UPDATE);

		return group;
	}

	private void _purgeCacheTags(
		Collection<String> cacheTags, long companyId,
		PermissionChecker permissionChecker) {

		if (cacheTags.isEmpty()) {
			return;
		}

		_cdnPurgeManager.purgeCacheTags(companyId, cacheTags);

		if (_log.isInfoEnabled()) {
			_log.info(
				StringBundler.concat(
					"User ", permissionChecker.getUserId(), " purged ",
					cacheTags, " from the CDN of company ", companyId));
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CDNManualPurgeHelper.class);

	private final CDNPurgeManager _cdnPurgeManager;
	private final ConfigurationProvider _configurationProvider;
	private final GroupLocalService _groupLocalService;
	private final ModelResourcePermission<Group> _groupModelResourcePermission;
	private final LayoutLocalService _layoutLocalService;

}