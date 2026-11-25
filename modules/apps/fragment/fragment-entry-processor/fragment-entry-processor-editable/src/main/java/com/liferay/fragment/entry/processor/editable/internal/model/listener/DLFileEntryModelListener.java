/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.entry.processor.editable.internal.model.listener;

import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.fragment.cache.FragmentEntryLinkCache;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.layout.model.LayoutClassedModelUsage;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Portal;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Alvaro Fernandez Gonzalez
 */
@Component(service = ModelListener.class)
public class DLFileEntryModelListener extends BaseModelListener<DLFileEntry> {

	@Override
	public void onAfterUpdate(
		DLFileEntry originalDLFileEntry, DLFileEntry dlFileEntry) {

		long fragmentEntryLinkClassNameId = _portal.getClassNameId(
			FragmentEntryLink.class);

		for (LayoutClassedModelUsage layoutClassedModelUsage :
				_layoutClassedModelUsageLocalService.
					getLayoutClassedModelUsages(
						_portal.getClassNameId(FileEntry.class),
						dlFileEntry.getFileEntryId())) {

			if (layoutClassedModelUsage.getContainerType() !=
					fragmentEntryLinkClassNameId) {

				continue;
			}

			_fragmentEntryLinkCache.removeFragmentEntryLinkCache(
				GetterUtil.getLong(layoutClassedModelUsage.getContainerKey()));
		}
	}

	@Reference
	private FragmentEntryLinkCache _fragmentEntryLinkCache;

	@Reference
	private LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService;

	@Reference
	private Portal _portal;

}