/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.repository.util;

import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerListFactory;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.repository.http.header.customizer.FileEntryHttpHeaderCustomizer;
import com.liferay.portal.kernel.repository.http.header.customizer.FileEntryResponseHeaderContributor;
import com.liferay.portal.kernel.repository.model.FileEntry;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * @author Adolfo Pérez
 */
public class FileEntryHttpHeaderCustomizerUtil {

	public static void contributeResponseHeaders(
		FileEntry fileEntry, HttpServletRequest httpServletRequest,
		HttpServletResponse httpServletResponse) {

		for (FileEntryResponseHeaderContributor
				fileEntryResponseHeaderContributor :
					_fileEntryResponseHeaderContributors) {

			try {
				fileEntryResponseHeaderContributor.contribute(
					fileEntry, httpServletRequest, httpServletResponse);
			}
			catch (Exception exception) {
				_log.error(
					"Unable to contribute response headers for file entry " +
						fileEntry.getFileEntryId(),
					exception);
			}
		}
	}

	public static String getHttpHeaderValue(
		FileEntry fileEntry, String httpHeaderName, String currentValue) {

		FileEntryHttpHeaderCustomizer fileEntryHttpHeaderCustomizer =
			_serviceTrackerMap.getService(httpHeaderName);

		if (fileEntryHttpHeaderCustomizer == null) {
			return currentValue;
		}

		return fileEntryHttpHeaderCustomizer.getHttpHeaderValue(
			fileEntry, currentValue);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		FileEntryHttpHeaderCustomizerUtil.class);

	private static final ServiceTrackerList<FileEntryResponseHeaderContributor>
		_fileEntryResponseHeaderContributors = ServiceTrackerListFactory.open(
			SystemBundleUtil.getBundleContext(),
			FileEntryResponseHeaderContributor.class);

	private static final ServiceTrackerMap
		<String, FileEntryHttpHeaderCustomizer> _serviceTrackerMap =
			ServiceTrackerMapFactory.openSingleValueMap(
				SystemBundleUtil.getBundleContext(),
				FileEntryHttpHeaderCustomizer.class, "http.header.name");

}