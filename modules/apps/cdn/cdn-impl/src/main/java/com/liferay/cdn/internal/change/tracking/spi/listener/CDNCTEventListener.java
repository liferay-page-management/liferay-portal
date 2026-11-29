/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.change.tracking.spi.listener;

import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.cdn.purge.CDNPurgeManager;
import com.liferay.change.tracking.constants.CTConstants;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.model.CTEntry;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTEntryLocalService;
import com.liferay.change.tracking.spi.listener.CTEventListener;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.service.PersistedModelLocalService;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.service.PersistedModelLocalServiceRegistryUtil;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = CTEventListener.class)
public class CDNCTEventListener implements CTEventListener {

	@Override
	public void onBeforePublish(long ctCollectionId) {
		CTCollection ctCollection = _ctCollectionLocalService.fetchCTCollection(
			ctCollectionId);

		if ((ctCollection == null) ||
			!_cdnPurgeManager.isEnabled(ctCollection.getCompanyId())) {

			return;
		}

		for (CTEntry ctEntry :
				_ctEntryLocalService.getCTCollectionCTEntries(ctCollectionId)) {

			String className = _portal.getClassName(
				ctEntry.getModelClassNameId());

			PersistedModelLocalService persistedModelLocalService =
				PersistedModelLocalServiceRegistryUtil.
					getPersistedModelLocalService(className);

			if ((persistedModelLocalService == null) ||
				!_serviceTrackerMap.containsKey(className)) {

				continue;
			}

			BaseModel<?> originalBaseModel = null;

			if (ctEntry.getChangeType() !=
					CTConstants.CT_CHANGE_TYPE_ADDITION) {

				try (SafeCloseable safeCloseable =
						CTCollectionThreadLocal.
							setProductionModeWithSafeCloseable()) {

					originalBaseModel =
						(BaseModel<?>)
							persistedModelLocalService.fetchPersistedModel(
								ctEntry.getModelClassPK());
				}
			}

			BaseModel<?> baseModel = null;

			if (ctEntry.getChangeType() !=
					CTConstants.CT_CHANGE_TYPE_DELETION) {

				try (SafeCloseable safeCloseable =
						CTCollectionThreadLocal.
							setCTCollectionIdWithSafeCloseable(
								ctCollectionId)) {

					baseModel =
						(BaseModel<?>)
							persistedModelLocalService.fetchPersistedModel(
								ctEntry.getModelClassPK());
				}
			}

			try (SafeCloseable safeCloseable =
					CTCollectionThreadLocal.
						setProductionModeWithSafeCloseable()) {

				_cdnPurgeManager.purge(originalBaseModel, baseModel);
			}
		}
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_serviceTrackerMap = ServiceTrackerMapFactory.openSingleValueMap(
			bundleContext, CDNPurgeCacheTagsContributor.class,
			"model.class.name");
	}

	@Deactivate
	protected void deactivate() {
		_serviceTrackerMap.close();
	}

	@Reference
	private CDNPurgeManager _cdnPurgeManager;

	@Reference
	private CTCollectionLocalService _ctCollectionLocalService;

	@Reference
	private CTEntryLocalService _ctEntryLocalService;

	@Reference
	private Portal _portal;

	private ServiceTrackerMap<String, CDNPurgeCacheTagsContributor>
		_serviceTrackerMap;

}