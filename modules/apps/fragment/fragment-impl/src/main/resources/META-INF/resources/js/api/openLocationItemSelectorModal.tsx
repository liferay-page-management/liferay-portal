/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {useModal} from '@clayui/modal';
import {ClayVerticalNav} from '@clayui/nav';
import {EConfigInURLBehavior} from '@liferay/frontend-data-set-web';
import {ItemSelectorModal} from '@liferay/frontend-js-item-selector-web';
import {render} from '@liferay/frontend-js-react-web';
import {useId} from 'frontend-js-components-web';
import {dateUtils, sub} from 'frontend-js-web';
import React, {useEffect, useMemo, useRef, useState} from 'react';

export type LocationItem = {
	className: string;
	classNameId: string;
	classPK: string;
	externalReferenceCode: string;
	title: string;
};

export type LocationObjectDefinition = {
	className: string;
	classNameId: number;
	label: string;
	objectFields: {
		label: string;
		name: string;
	}[];
	restContextPath: string;
	scope: string;
	titleObjectFieldBusinessType?: string;
	titleObjectFieldName: string;
};

type Entry = Record<string, any>;

type Props = {
	className?: string;
	objectDefinitions: LocationObjectDefinition[];
	onSelect: (item: LocationItem) => void;
};

function getAPIURL(objectDefinition: LocationObjectDefinition) {
	if (objectDefinition.scope === 'company') {
		return objectDefinition.restContextPath;
	}

	return `${objectDefinition.restContextPath}/scopes/${Liferay.ThemeDisplay.getScopeGroupId()}`;
}

function getDescription(entry: Entry) {
	const date = dateUtils.fromNow(new Date(entry.dateModified));

	if (entry.creator?.name) {
		return sub(
			Liferay.Language.get('modified-x-by-x'),
			date,
			entry.creator.name
		);
	}

	return sub(Liferay.Language.get('modified-x'), date);
}

export function getTitle(entry: Entry, titleObjectFieldName: string) {
	const title = entry[titleObjectFieldName];

	return String(title?.name ?? title ?? entry.id);
}

function LocationItemSelectorModal({
	className,
	objectDefinitions,
	onSelect,
}: Props) {
	const {observer, onOpenChange, open} = useModal({defaultOpen: true});

	const id = useId();

	const [selectedObjectDefinition, setSelectedObjectDefinition] = useState(
		() =>
			objectDefinitions.find(
				(objectDefinition) => objectDefinition.className === className
			) ?? objectDefinitions[0]
	);

	const titleObjectFieldNameRef = useRef(
		selectedObjectDefinition.titleObjectFieldName
	);

	useEffect(() => {
		titleObjectFieldNameRef.current =
			selectedObjectDefinition.titleObjectFieldName;
	}, [selectedObjectDefinition]);

	const fdsProps = useMemo(
		() => ({
			configInURLBehavior: EConfigInURLBehavior.OFF,
			id,
			views: [
				{
					contentRenderer: 'list',
					name: 'list',
					schema: {
						description: 'description',
						sticker: 'sticker',
						symbol: 'symbol',
						title: 'title',
					},
					setItemComponentProps: ({
						item,
						props,
					}: {
						item: Entry;
						props: Record<string, any>;
					}) => ({
						...props,
						item: {
							...item,
							description: getDescription(item),
							sticker: {
								displayType: 'secondary',
								shape: 'user-icon',
							},
							symbol: 'user',
							title: getTitle(
								item,
								titleObjectFieldNameRef.current
							),
						},
					}),
				},
			],
		}),
		[id]
	);

	if (!open) {
		return null;
	}

	return (
		<ItemSelectorModal<Entry>
			apiURL={getAPIURL(selectedObjectDefinition)}
			fdsProps={fdsProps}
			itemTypeLabel={Liferay.Language.get('item')}
			items={[]}
			locator={{
				id: 'id',
				label:
					selectedObjectDefinition.titleObjectFieldBusinessType ===
					'Picklist'
						? `${selectedObjectDefinition.titleObjectFieldName}.name`
						: selectedObjectDefinition.titleObjectFieldName,
				value: 'id',
			}}
			observer={observer}
			onItemsChange={(entries) => {
				const [entry] = entries;

				if (!entry) {
					return;
				}

				const pathname = entry.actions?.get?.href
					? new URL(entry.actions.get.href).pathname
					: '';

				const entryObjectDefinition =
					objectDefinitions.find((objectDefinition) =>
						pathname.startsWith(
							`${objectDefinition.restContextPath}/`
						)
					) ?? selectedObjectDefinition;

				onSelect({
					className: entryObjectDefinition.className,
					classNameId: String(entryObjectDefinition.classNameId),
					classPK: String(entry.id),
					externalReferenceCode: entry.externalReferenceCode,
					title: getTitle(
						entry,
						entryObjectDefinition.titleObjectFieldName
					),
				});
			}}
			onOpenChange={onOpenChange}
			open={open}
			sidebar={
				<ClayVerticalNav
					aria-label={Liferay.Language.get('objects')}
					displayType="primary"
					items={objectDefinitions.map((objectDefinition) => ({
						active:
							objectDefinition.className ===
							selectedObjectDefinition.className,
						label: objectDefinition.label,
						onClick: () =>
							setSelectedObjectDefinition(objectDefinition),
						textValue: objectDefinition.label,
					}))}
					stacked
				/>
			}
		/>
	);
}

export function openLocationItemSelectorModal(props: Props) {
	return render(
		LocationItemSelectorModal,
		props,
		document.createElement('div')
	);
}
