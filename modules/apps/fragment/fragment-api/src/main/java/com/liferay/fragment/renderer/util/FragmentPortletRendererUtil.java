/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.renderer.util;

import com.liferay.fragment.exception.FragmentEntryContentException;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.petra.io.unsync.UnsyncStringWriter;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactoryUtil;
import com.liferay.portal.kernel.portlet.constants.PortletPreferencesFactoryConstants;
import com.liferay.portal.kernel.servlet.PipingServletResponse;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.taglib.portletext.RuntimeTag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * @author Pavel Savinov
 */
public class FragmentPortletRendererUtil {

	public static String renderPortlet(
			FragmentEntryLink fragmentEntryLink,
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, String portletName,
			String instanceId, String defaultPreferences)
		throws PortalException {

		UnsyncStringWriter unsyncStringWriter = new UnsyncStringWriter();

		try {
			boolean persistSettings = _isInheritedFromMaster(
				fragmentEntryLink, httpServletRequest);

			if (persistSettings && _isDepotLayout(httpServletRequest)) {
				_addLayoutPortletPreferences(
					defaultPreferences, httpServletRequest, instanceId,
					portletName);

				persistSettings = false;
			}

			RuntimeTag.doTag(
				portletName, instanceId, StringPool.BLANK,
				PortletPreferencesFactoryConstants.
					SETTINGS_SCOPE_PORTLET_INSTANCE,
				defaultPreferences, persistSettings, null, httpServletRequest,
				new PipingServletResponse(
					httpServletResponse, unsyncStringWriter));
		}
		catch (Exception exception) {
			throw new FragmentEntryContentException(exception);
		}

		return unsyncStringWriter.toString();
	}

	private static void _addLayoutPortletPreferences(
		String defaultPreferences, HttpServletRequest httpServletRequest,
		String instanceId, String portletName) {

		String layoutMode = ParamUtil.getString(
			httpServletRequest, "p_l_mode", Constants.VIEW);

		if (layoutMode.equals(Constants.PREVIEW)) {
			return;
		}

		String portletId = portletName;

		if (Validator.isNotNull(instanceId) && !instanceId.equals("0")) {
			portletId = PortletIdCodec.encode(portletName, instanceId);
		}

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		PortletPreferencesFactoryUtil.getLayoutPortletSetup(
			themeDisplay.getLayout(), portletId, defaultPreferences);
	}

	private static boolean _isDepotLayout(
		HttpServletRequest httpServletRequest) {

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		Layout layout = themeDisplay.getLayout();

		Group group = layout.getGroup();

		return group.isDepot();
	}

	private static boolean _isInheritedFromMaster(
		FragmentEntryLink fragmentEntryLink,
		HttpServletRequest httpServletRequest) {

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		if ((themeDisplay == null) || (fragmentEntryLink.getPlid() == 0) ||
			(fragmentEntryLink.getPlid() == themeDisplay.getPlid())) {

			return false;
		}

		Layout layout = themeDisplay.getLayout();

		if (layout == null) {
			return false;
		}

		if (fragmentEntryLink.getPlid() == layout.getMasterLayoutPlid()) {
			return true;
		}

		if (_log.isWarnEnabled()) {
			_log.warn(
				StringBundler.concat(
					"Skipping shared preferences for fragment entry link ",
					fragmentEntryLink.getFragmentEntryLinkId(), " with PLID ",
					fragmentEntryLink.getPlid(),
					" because it does not belong to the master of layout ",
					themeDisplay.getPlid()));
		}

		return false;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		FragmentPortletRendererUtil.class);

}