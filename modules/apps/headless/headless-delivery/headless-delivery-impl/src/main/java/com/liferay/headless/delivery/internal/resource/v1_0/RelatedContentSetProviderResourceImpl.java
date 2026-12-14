/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.internal.resource.v1_0;

import com.liferay.asset.kernel.AssetRendererFactoryRegistryUtil;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetRendererFactory;
import com.liferay.headless.delivery.dto.v1_0.RelatedContentSetProvider;
import com.liferay.headless.delivery.internal.resource.v1_0.util.ContentSetProviderUtil;
import com.liferay.headless.delivery.resource.v1_0.RelatedContentSetProviderResource;
import com.liferay.info.collection.provider.RelatedInfoItemCollectionProvider;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.permission.GroupPermissionUtil;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;

import jakarta.ws.rs.BadRequestException;

import java.util.ArrayList;
import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * @author Thiago Buarque
 */
@Component(
	properties = "OSGI-INF/liferay/rest/v1_0/related-content-set-provider.properties",
	scope = ServiceScope.PROTOTYPE,
	service = RelatedContentSetProviderResource.class
)
public class RelatedContentSetProviderResourceImpl
	extends BaseRelatedContentSetProviderResourceImpl {

	@Override
	public Page<RelatedContentSetProvider>
			getSiteRelatedContentSetProvidersPage(
				Long siteId, String search, String sourceItemType,
				Pagination pagination)
		throws Exception {

		if (sourceItemType == null) {
			throw new BadRequestException("Source item type is null");
		}

		GroupPermissionUtil.check(
			PermissionThreadLocal.getPermissionChecker(), siteId,
			ActionKeys.VIEW);

		return ContentSetProviderUtil.getContentSetProvidersPage(
			_groupLocalService.getGroup(siteId), _layoutServiceContextHelper,
			pagination, search, RelatedContentSetProvider::getTitle,
			() -> _getRelatedContentSetProviders(sourceItemType), contextUser);
	}

	private List<RelatedContentSetProvider> _getRelatedContentSetProviders(
		String sourceItemType) {

		List<RelatedContentSetProvider> relatedContentSetProviders =
			new ArrayList<>();

		for (String sourceItemClassName :
				_getSourceItemClassNames(sourceItemType)) {

			relatedContentSetProviders.addAll(
				transform(
					_infoItemServiceRegistry.getAllInfoItemServices(
						(Class<RelatedInfoItemCollectionProvider<?, ?>>)
							(Class<?>)RelatedInfoItemCollectionProvider.class,
						sourceItemClassName),
					relatedInfoItemCollectionProvider -> {
						if (!relatedInfoItemCollectionProvider.isAvailable()) {
							return null;
						}

						return _toRelatedContentSetProvider(
							relatedInfoItemCollectionProvider);
					}));
		}

		return relatedContentSetProviders;
	}

	private List<String> _getSourceItemClassNames(String sourceItemType) {
		List<String> sourceItemClassNames = new ArrayList<>();

		sourceItemClassNames.add(sourceItemType);

		AssetRendererFactory<?> assetRendererFactory =
			AssetRendererFactoryRegistryUtil.getAssetRendererFactoryByClassName(
				_infoSearchClassMapperRegistry.getSearchClassName(
					sourceItemType));

		if (assetRendererFactory != null) {
			sourceItemClassNames.add(AssetEntry.class.getName());
		}

		return sourceItemClassNames;
	}

	private RelatedContentSetProvider _toRelatedContentSetProvider(
		RelatedInfoItemCollectionProvider<?, ?>
			relatedInfoItemCollectionProvider) {

		String collectionItemClassName =
			relatedInfoItemCollectionProvider.getCollectionItemClassName();
		String formVariationKey = ContentSetProviderUtil.getItemSubtype(
			relatedInfoItemCollectionProvider);
		String label = relatedInfoItemCollectionProvider.getLabel(
			contextAcceptLanguage.getPreferredLocale());
		String relatedInfoItemCollectionProviderKey =
			relatedInfoItemCollectionProvider.getKey();
		String sourceItemClassName =
			relatedInfoItemCollectionProvider.getSourceItemClassName();

		return new RelatedContentSetProvider() {
			{
				setItemSubtype(() -> formVariationKey);
				setItemType(() -> collectionItemClassName);
				setKey(() -> relatedInfoItemCollectionProviderKey);
				setSourceItemType(() -> sourceItemClassName);
				setTitle(() -> label);
			}
		};
	}

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;

	@Reference
	private LayoutServiceContextHelper _layoutServiceContextHelper;

}