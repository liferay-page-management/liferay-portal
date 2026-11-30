/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayButtonWithIcon} from '@clayui/button';
import {ClayDropDownWithItems} from '@clayui/drop-down';
import ClayForm, {ClayInput, ClaySelectWithOption} from '@clayui/form';
import {useId} from 'frontend-js-components-web';
import {createResourceURL, fetch, sub} from 'frontend-js-web';
import React, {useEffect, useState} from 'react';

import {
	LocationItem,
	LocationObjectDefinition,
	getTitle,
	openLocationItemSelectorModal,
} from './openLocationItemSelectorModal';

import type {ConfigurationCustomComponentProps} from '@liferay/layout-js-components-web';

const EDITOR_PORTLET_ID =
	'com_liferay_layout_content_page_editor_web_internal_portlet_ContentPageEditorPortlet';

const OBJECT_DEFINITIONS_RESOURCE_COMMAND =
	'/location_map_fragment/get_location_object_definitions';

const SOURCE_TYPES = {
	content: 'content',
	structure: 'structure',
};

type Values = {
	fieldName?: string;
	item?: Partial<LocationItem>;
};

export function LocationMapConfigurationFields({
	collectionItem,
	onValueSelect,
	values,
}: ConfigurationCustomComponentProps<Values>) {
	const fieldId = useId();

	const [displayPageObjectDefinition, setDisplayPageObjectDefinition] =
		useState<LocationObjectDefinition | null>(null);
	const [entryTitle, setEntryTitle] = useState('');
	const [objectDefinitions, setObjectDefinitions] = useState<
		LocationObjectDefinition[]
	>([]);
	const [sourceType, setSourceType] = useState(
		values.item?.className ? SOURCE_TYPES.content : SOURCE_TYPES.structure
	);

	useEffect(() => {
		const fetchObjectDefinitions = async () => {
			const response = await fetch(
				createResourceURL(window.location.href, {
					p_p_id: EDITOR_PORTLET_ID,
					p_p_resource_id: OBJECT_DEFINITIONS_RESOURCE_COMMAND,
				}).href
			);

			if (!response.ok) {
				return;
			}

			const responseJSON = (await response.json()) as {
				displayPageObjectDefinition: LocationObjectDefinition | null;
				objectDefinitions: LocationObjectDefinition[];
			};

			setDisplayPageObjectDefinition(
				responseJSON.displayPageObjectDefinition
			);
			setObjectDefinitions(responseJSON.objectDefinitions);
		};

		fetchObjectDefinitions();
	}, []);

	const item: Partial<LocationItem> | undefined = collectionItem
		? {
				className: collectionItem.className,
				classPK: String(collectionItem.classPK),
				title: collectionItem.title,
			}
		: values.item;

	const objectDefinition = objectDefinitions.find(
		(objectDefinition) => objectDefinition.className === item?.className
	);

	useEffect(() => {
		setEntryTitle('');

		if (!item?.classPK || !objectDefinition) {
			return;
		}

		const fetchEntryTitle = async () => {
			const response = await fetch(
				`${objectDefinition.restContextPath}/${item.classPK}`
			);

			if (!response.ok) {
				return;
			}

			setEntryTitle(
				getTitle(
					await response.json(),
					objectDefinition.titleObjectFieldName
				)
			);
		};

		fetchEntryTitle();
	}, [item?.classPK, objectDefinition]);

	const structureSource =
		!collectionItem &&
		displayPageObjectDefinition &&
		sourceType === SOURCE_TYPES.structure;

	const objectFields =
		(structureSource
			? displayPageObjectDefinition.objectFields
			: objectDefinition?.objectFields) ?? [];

	const fieldName = objectFields.some(
		(objectField) => objectField.name === values.fieldName
	)
		? values.fieldName
		: objectFields[0]?.name;

	return (
		<div className="w-100">
			{!collectionItem && displayPageObjectDefinition && (
				<SourceSelect
					label={displayPageObjectDefinition.label}
					onChange={(newSourceType) => {
						setSourceType(newSourceType);

						if (item?.className) {
							onValueSelect('item', {});
						}
					}}
					value={sourceType}
				/>
			)}

			{!structureSource && (
				<ItemField
					item={item}
					objectDefinitions={objectDefinitions}
					onSelect={(newItem) => onValueSelect('item', newItem)}
					showEditControls={!collectionItem}
					title={entryTitle || item?.title || ''}
				/>
			)}

			<ClayForm.Group small>
				<label htmlFor={fieldId}>{Liferay.Language.get('field')}</label>

				<ClaySelectWithOption
					disabled={!objectFields.length}
					id={fieldId}
					onChange={(event) =>
						onValueSelect('fieldName', event.target.value)
					}
					options={objectFields.map((objectField) => ({
						label: objectField.label,
						value: objectField.name,
					}))}
					sizing="sm"
					value={fieldName ?? ''}
				/>
			</ClayForm.Group>
		</div>
	);
}

function SourceSelect({
	label,
	onChange,
	value,
}: {
	label: string;
	onChange: (sourceType: string) => void;
	value: string;
}) {
	const id = useId();

	return (
		<ClayForm.Group small>
			<label htmlFor={id}>{Liferay.Language.get('source')}</label>

			<ClaySelectWithOption
				className="pr-4 text-truncate"
				id={id}
				onChange={(event) => onChange(event.target.value)}
				options={[
					{
						label: sub(Liferay.Language.get('x-default'), label),
						value: SOURCE_TYPES.structure,
					},
					{
						label: Liferay.Language.get('specific-content'),
						value: SOURCE_TYPES.content,
					},
				]}
				sizing="sm"
				value={value}
			/>
		</ClayForm.Group>
	);
}

function ItemField({
	item,
	objectDefinitions,
	onSelect,
	showEditControls,
	title,
}: {
	item?: Partial<LocationItem>;
	objectDefinitions: LocationObjectDefinition[];
	onSelect: (item: Partial<LocationItem>) => void;
	showEditControls: boolean;
	title: string;
}) {
	const id = useId();

	const itemLabel = Liferay.Language.get('item');

	const optionsLabel = sub(Liferay.Language.get('view-x-options'), itemLabel);

	const selectLabel = sub(
		item?.className
			? Liferay.Language.get('change-x')
			: Liferay.Language.get('select-x'),
		itemLabel
	);

	return (
		<ClayForm.Group small>
			<label htmlFor={id}>{itemLabel}</label>

			<ClayInput.Group small>
				<ClayInput.GroupItem>
					<ClayInput
						id={id}
						placeholder={sub(
							Liferay.Language.get('no-x-selected'),
							itemLabel
						)}
						readOnly
						sizing="sm"
						value={title}
					/>
				</ClayInput.GroupItem>

				{showEditControls && (
					<>
						<ClayInput.GroupItem shrink>
							<ClayButtonWithIcon
								aria-label={selectLabel}
								disabled={!objectDefinitions.length}
								displayType="secondary"
								onClick={() =>
									openLocationItemSelectorModal({
										className: item?.className,
										objectDefinitions,
										onSelect,
									})
								}
								size="sm"
								symbol={item?.className ? 'change' : 'plus'}
								title={selectLabel}
							/>
						</ClayInput.GroupItem>

						{item?.className && (
							<ClayInput.GroupItem shrink>
								<ClayDropDownWithItems
									items={[
										{
											label: sub(
												Liferay.Language.get(
													'remove-x'
												),
												itemLabel
											),
											onClick: () => onSelect({}),
											symbolLeft: 'trash',
										},
									]}
									menuElementAttrs={{
										containerProps: {className: 'cadmin'},
									}}
									trigger={
										<ClayButtonWithIcon
											aria-label={optionsLabel}
											displayType="secondary"
											size="sm"
											symbol="ellipsis-v"
											title={optionsLabel}
										/>
									}
								/>
							</ClayInput.GroupItem>
						)}
					</>
				)}
			</ClayInput.Group>
		</ClayForm.Group>
	);
}
